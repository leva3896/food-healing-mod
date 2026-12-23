#!/usr/bin/env python3
"""Offline, stdlib-only publication guard. Reports locations, never matched values.

Exit 0: no blocking findings; 1: blocking or unreadable scope. No file mutations.
Credential stores are blocked by filename and never opened, including Git blobs.
"""
from __future__ import annotations
import argparse
import collections
import hashlib
import ipaddress
import json
import os
from pathlib import Path
import re
import stat
import subprocess
import zlib
import sys
import zipfile
import io

HOME = re.compile(r'(?i)(?:[a-z]:[/\\]Users[/\\]|/(?:Users|home)/)(?!<)[\w.-]+')
ABSOLUTE = re.compile(r'(?i)(?<![a-z0-9])(?:[a-z]:[/\\]+(?=[\w-])|/(?:Users|home)/(?=[\w-]))')
EMAIL = re.compile(r'(?<![\w.+-])[\w.+-]+@[\w.-]+\.[a-zA-Z]{2,}\b')
UUID = re.compile(r'\b[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}\b')
IP = re.compile(r'(?<![\w.])(?:\d{1,3}\.){3}\d{1,3}(?![\w.])')
SECRET = re.compile(r'-----BEGIN (?:[A-Z ]+ )?PRIVATE KEY(?: BLOCK)?-----|\bgh[pousr]_[A-Za-z0-9]{30,}\b|\bgithub_pat_[A-Za-z0-9_]{40,}\b|\bsk-(?:proj-)?[A-Za-z0-9_-]{24,}\b|\b(?:AKIA|ASIA)[0-9A-Z]{16}\b|\beyJ[A-Za-z0-9_-]{15,}\.[A-Za-z0-9_-]{15,}\.[A-Za-z0-9_-]{15,}\b|\b[A-Za-z0-9_-]{24,}\.[A-Za-z0-9_-]{6}\.[A-Za-z0-9_-]{27,}\b')
ASSIGN = re.compile(r'(?i)\b(password|passwd|api[_-]?key|client[_-]?secret|access[_-]?token|refresh[_-]?token|session[_-]?token|secret[_-]?key|OPENAI_API_KEY|AWS_SECRET_ACCESS_KEY|cookie|authorization)["\x27]?\s*[=:]\s*["\x27]?([^\s"\x27`,;<>}{)]+)')
BEARER = re.compile(r'(?i)\bBearer\s+([a-z0-9_.~+/-]{12,}=*)')
BASIC = re.compile(r'(?i)\bAuthorization["\x27]?\s*:\s*["\x27]?Basic\s+[A-Za-z0-9+/]{8,}={0,2}')
CONTEXT = re.compile(r'(?i)account|profile|アカウント|認証|本人|正規MSA|selected user|username|Player UUID|実UUID|実player owner')
ACCOUNT = re.compile(r'(?i)(?:Prism\s+profile|Minecraft\s+account(?:\s+name)?|Microsoft\s+account|account\s+(?:name|display\s*name)|username|選択account|正規MSA|アカウント(?:名|表示名))\s*[=:：]?\s*[`"\x27]([A-Za-z0-9_@.+-]{3,64})[`"\x27]')
ACCOUNT_BARE = re.compile(r'(?i)(?:Prism\s+profile|Minecraft\s+account(?:\s+name)?|Microsoft\s+account|account\s+(?:name|display\s*name)|username|アカウント(?:名|表示名))\s*[:=：]\s*([A-Za-z0-9_@.+-]{3,64})')
HOST = re.compile(r'(?i)\b(?:hostname|computername|VPN[_ -]?endpoint|remote[_ -]?host|machine[_ -]?name)\s*[=:]\s*[`"\x27]?([A-Za-z0-9][A-Za-z0-9._-]{2,})')
PUBLIC_URL = re.compile(r'https://(?:github\.com|raw\.githubusercontent\.com)/[^\s`<>"\x27)]+')
SENSITIVE = re.compile(r'(?i)(?:^|/)(?:\.env(?:\..*)?|\.git-credentials|accounts\.json|.*cookies.*|credentials(?:\.[^/]*)?|.*credential.*\.(?:db|json)|id_(?:rsa|dsa|ecdsa|ed25519)|.*\.(?:pem|key|p12|pfx)|.*(?:oauth|token|keychain).*\.(?:db|json)|Login Data)$')
PRIVATE_ROOTS = ('build/', 'run/', 'run-data/', '.gradle/', 'logs/', 'crash-reports/', 'screenshots/', 'backups/', 'verification/', 'runtime/', 'runtimes/', '.privacy-local/')
SAFE_WORDS = {'null', 'none', 'false', 'true', 'redacted', 'placeholder', 'example', 'test', 'dummy', 'changeme', 'localhost', '127.0.0.1', '0.0.0.0'}
CLASS = {'SECRET':('A_CRITICAL_SECRET','CRITICAL'), 'ACCOUNT':('B_ACCOUNT_PERSONAL','HIGH'), 'LOCAL':('C_LOCAL_ENVIRONMENT','MEDIUM'), 'NETWORK':('D_NETWORK','MEDIUM'), 'PUBLIC':('E_PUBLIC_PROJECT','INFO')}

def git(repo, *args):
    env = {**os.environ, "GIT_OPTIONAL_LOCKS": "0", "GIT_NO_LAZY_FETCH": "1",
           "LC_ALL": "C", "GIT_TERMINAL_PROMPT": "0", "GIT_LITERAL_PATHSPECS": "1"}
    p = subprocess.run(["git", "--no-optional-locks", *args], cwd=repo, env=env,
                       stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    if p.returncode:
        raise RuntimeError("Git read failed")
    return p.stdout


def sensitive(path):
    name = path.replace("\\", "/")
    parts = name.casefold().split("/")
    return (bool(SENSITIVE.search(name)) or any(SENSITIVE.fullmatch(p) for p in parts)
            or any(p in {".git", ".ssh", ".aws", "keychains", "auth-cache",
                         "launcher_accounts.json", "launcher_accounts_microsoft_store.json",
                         "login data", "web data", "logins.json"} for p in parts))


def safe_path(path):
    # Do not show a matched token, account identifier or local prefix as a filename.
    path = path.replace("\\", "/")
    if HOME.search(path) or Path(path).is_absolute() or ABSOLUTE.search(path):
        return "<LOCAL_PATH>"
    if any(rx.search(path) for rx in (SECRET, ASSIGN, BEARER, BASIC, ACCOUNT, ACCOUNT_BARE, HOST)):
        return "<SENSITIVE_PATH>"
    path = EMAIL.sub("<PRIVATE_EMAIL>", path)
    path = UUID.sub("<UUID_REDACTED>", path)
    path = IP.sub("<ADDRESS>", path)
    return "".join(c if c.isprintable() else "?" for c in path)


def unsafe_path(name):
    if not name or name.startswith(("/", "\\")) or "\\" in name or ":" in name:
        return True
    for part in name.split("/"):
        if (not part or part in (".", "..") or part[-1] in " ."
                or any(ord(c) < 32 or c in '<>"|?*' for c in part)
                or re.fullmatch(r"(?i)(?:con|prn|aux|nul|com[1-9]|lpt[1-9])(?:\..*)?", part)):
            return True
    return False


def excluded(name):
    # Match on a path separator, not a filename such as build.gradle.
    value = name.casefold().rstrip("/") + "/"
    return value.startswith(PRIVATE_ROOTS)


def local_path(repo, name):
    """Walk each component before reading. Reject parent symlinks and NTFS reparse points."""
    if unsafe_path(name) or sensitive(name) or excluded(name):
        raise RuntimeError("disallowed input")
    item = repo
    for part in name.split("/"):
        item = item / part
        info = item.lstat()
        if (stat.S_ISLNK(info.st_mode)
                or getattr(info, "st_file_attributes", 0) & stat.FILE_ATTRIBUTE_REPARSE_POINT):
            raise RuntimeError("redirected file")
    if not item.resolve(strict=True).is_relative_to(repo):
        raise RuntimeError("outside repository")
    return item


def local_bytes(repo, name):
    item = local_path(repo, name)
    before = item.stat()
    if before.st_size > FILE_LIMIT or not stat.S_ISREG(before.st_mode):
        raise RuntimeError("not a file")
    with item.open("rb") as handle:
        if not os.path.samestat(before, os.fstat(handle.fileno())):
            raise RuntimeError("input changed")
        data = handle.read(before.st_size + 1)
    end = item.lstat()
    if (not os.path.samestat(before, end) or len(data) != end.st_size
            or before.st_mtime_ns != end.st_mtime_ns):
        raise RuntimeError("input changed")
    return data


def load_optional(repo, name):
    try:
        local_path(repo, name)
    except FileNotFoundError:
        return {}
    return json.loads(local_bytes(repo, name).decode("utf-8-sig"))


def finding(rule, path, line, kind, blocking=True, **extra):
    category, severity = CLASS[kind]
    return dict(rule=rule, path=safe_path(path), line=line, classification=category,
                severity=severity, blocking=blocking, **extra)


def read_allowlist(repo):
    data = load_optional(repo, "tools/privacy_guard_allowlist.json")
    result = {}
    for v in data.get("reviewedUuidLines", []):
        if (v["rule"] != "RULE_UUID_REVIEW_REQUIRED" or not v["reason"].strip()
                or unsafe_path(v["path"]) or not re.fullmatch("[0-9a-f]{64}", v["lineSha256"])):
            raise ValueError("bad technical approval")
        result[(v["path"], v["lineSha256"])] = v["reason"]
    return result


def classify_text(text,path,allow=None,known=None):
    allow=allow or {}; known=known or set(); out=[]
    for num,line in enumerate(text.splitlines(),1):
        public=PUBLIC_URL.sub('<PUBLIC_PROJECT_URL>',line)
        if SECRET.search(line):out.append(finding('RULE_SECRET_SHAPE',path,num,'SECRET'))
        for m in ASSIGN.finditer(line):
            value=m.group(2)
            if len(value)>=8 and value.lower() not in SAFE_WORDS and not value.startswith(('$','%','os.','System.','process.')):
                out.append(finding('RULE_SECRET_ASSIGNMENT',path,num,'SECRET'))
        if any(m.group(1).lower() not in SAFE_WORDS for m in BEARER.finditer(line)):out.append(finding('RULE_BEARER',path,num,'SECRET'))
        if BASIC.search(line):out.append(finding('RULE_BASIC_AUTH',path,num,'SECRET'))
        if HOME.search(line):out.append(finding('RULE_LOCAL_HOME',path,num,'LOCAL'))
        elif ABSOLUTE.search(line):out.append(finding('RULE_LOCAL_ABSOLUTE',path,num,'LOCAL'))
        for m in EMAIL.finditer(line):
            domain=m.group().split('@',1)[1].lower()
            if domain=='users.noreply.github.com' or domain in ('example.com','example.org','example.net'):
                out.append(finding('RULE_PUBLIC_EMAIL_EXAMPLE',path,num,'PUBLIC',False))
            else:out.append(finding('RULE_PERSONAL_EMAIL',path,num,'ACCOUNT'))
        if ACCOUNT.search(public) or ACCOUNT_BARE.search(public) or any(re.search(r'(?<![\w])'+re.escape(v)+r'(?![\w])',public,re.I) for v in known if len(v)>=3):
            out.append(finding('RULE_ACCOUNT_IDENTIFIER',path,num,'ACCOUNT'))
        if UUID.search(line):
            approved=(path,hashlib.sha256(line.encode('utf-8')).hexdigest()) in allow
            if approved:out.append(finding('RULE_REVIEWED_TECHNICAL_UUID',path,num,'PUBLIC',False))
            else:out.append(finding('RULE_UUID_REVIEW_REQUIRED',path,num,'ACCOUNT'))
        for m in IP.finditer(line):
            try: address=ipaddress.ip_address(m.group())
            except ValueError:continue
            # Dotted MOD versions are not network identifiers without network context.
            network=bool(re.search(r'(?i)\b(?:IP|host|address|server-ip|bind|endpoint)\b|https?://',line))
            if address.is_loopback or address.is_unspecified:continue
            if network:out.append(finding('RULE_NETWORK_ADDRESS',path,num,'NETWORK'))
        for m in HOST.finditer(public):
            if m.group(1).lower() not in SAFE_WORDS:out.append(finding('RULE_HOST_IDENTIFIER',path,num,'NETWORK'))
    return out

def discover_identifiers(texts):
    """Ephemeral matching context only; never serialized or hashed."""
    values=set()
    for text in texts:
        for m in HOME.finditer(text):values.add(re.split(r'[/\\]',m.group())[-1])
        for m in ACCOUNT.finditer(text):values.add(m.group(1))
        for m in ACCOUNT_BARE.finditer(text):values.add(m.group(1))
    return {v for v in values if v.lower() not in SAFE_WORDS}

def decode(data):
    if data.startswith((b'\xff\xfe', b'\xfe\xff')):
        try:
            return data.decode('utf-16')
        except UnicodeDecodeError:
            return None
    if b'\0' in data[:8192]:return None
    try:return data.decode('utf-8-sig')
    except UnicodeDecodeError:return None

FILE_LIMIT = 256 * 1024 * 1024
ENTRY_LIMIT = 2_000_000
TOP_LEVEL_LIMIT = 256_000_000
NESTED_LIMIT = 128_000_000
MEMBER_LIMIT = 20_000
DEPTH_LIMIT = 4


def strings(data):
    return "\n".join(s.decode("ascii") for s in re.findall(rb"[\x20-\x7e]{8,}", data))


def archive(name, data):
    return (name.lower().endswith((".jar", ".zip", ".war", ".ear", ".jmod"))
            or data.startswith(b"PK") or b"PK\x05\x06" in data[-65557:])


def binary_review(data, path, allow):
    """Inspect the original strings AND archive payloads. No extraction, execution or password."""
    allow = allow or {}
    out = []
    identifiers = set()
    budget = [MEMBER_LIMIT, TOP_LEVEL_LIMIT, NESTED_LIMIT]

    def report(rule, chain, kind="LOCAL", **detail):
        out.append(finding(rule, path, None, kind, entry=chain, **detail))

    def review(text, chain, scope, approvals=None):
        for f in classify_text(text, path, approvals):
            f.update(entry=chain, scope=scope)
            out.append(f)

    def walk(raw, label, chain, depth):
        if not archive(label, raw):
            review(strings(raw), chain, "strings", allow if not depth else {})
            return
        if depth > DEPTH_LIMIT:
            report("RULE_ARCHIVE_DEPTH", chain)
            return
        try:
            with zipfile.ZipFile(io.BytesIO(raw)) as z:
                seen = set()
                review(strings(raw), chain, "archive-strings")
                for info in z.infolist():
                    budget[0] -= 1
                    if budget[0] < 0:
                        report("RULE_ARCHIVE_COUNT", chain)
                        return
                    n = info.orig_filename
                    item = n[:-1] if n.endswith("/") else n
                    here = (chain + "!/" if chain else "") + safe_path(n)
                    if sensitive(item):
                        report("RULE_SENSITIVE_ARCHIVE_ENTRY", here, "SECRET")
                        continue
                    if (n != info.filename or unsafe_path(item) or item.casefold() in seen
                            or stat.S_ISLNK(info.external_attr >> 16) or info.flag_bits & 1):
                        report("RULE_UNSAFE_ARCHIVE_ENTRY", here)
                        continue
                    seen.add(item.casefold())
                    review(n, here, "entry-name")
                    # Keep the per-entry rule. A deep tree must not consume the budget for siblings.
                    bucket = 1 if depth == 0 else 2
                    if info.file_size > ENTRY_LIMIT or info.file_size > budget[bucket]:
                        reason = "member" if info.file_size > ENTRY_LIMIT else "aggregate"
                        report("RULE_BINARY_ENTRY_REVIEW_REQUIRED", here, limit=reason)
                        continue
                    budget[bucket] -= info.file_size
                    try:
                        payload = z.read(info)
                        if len(payload) != info.file_size or (info.is_dir() and payload):
                            raise ValueError("invalid member")
                    except (OSError, ValueError, RuntimeError, EOFError, zipfile.BadZipFile, zlib.error):
                        report("RULE_BINARY_REVIEW_REQUIRED", here)
                        continue
                    if info.is_dir():
                        continue
                    if archive(n, payload):
                        walk(payload, n, here, depth + 1)
                        continue
                    text = decode(payload)
                    scope = "member-text" if text is not None else "member-strings"
                    if text is None:
                        text = strings(payload)
                    # No trust by basename. The class, its full binary and line must all match.
                    member_rules = {}
                    if n.endswith(".class") and UUID.search(text):
                        member = "class-sha256/" + n + "/" + sha256(payload)
                        member_rules = {(path, line): reason for (key, line), reason in allow.items()
                                        if key == member}
                    if scope == "member-text" and payload.startswith((b"\xff\xfe", b"\xfe\xff")):
                        review(strings(payload), here, "member-strings")
                    if scope == "member-text":
                        identifiers.update(discover_identifiers([text]))
                    review(text, here, scope, member_rules)
        except (OSError, ValueError, RuntimeError, EOFError, zipfile.BadZipFile, zlib.error):
            report("RULE_BINARY_REVIEW_REQUIRED", chain)

    walk(data, path, "", 0)
    for f in out:
        if any(k.casefold() in f.get("entry", "").casefold() for k in identifiers):
            f["entry"] = "<PERSONAL_PATH>"
    return out


def scan_records(records, allow=None):
    """records=(relative path, lazy reader). Content is never returned in diagnostics."""
    records = list(records)
    out, texts, meta, verified = [], [], [], []
    binaries = 0
    for path, reader in records:
        if sensitive(path):
            out.append(finding("RULE_SENSITIVE_FILENAME", path, None, "SECRET"))
            continue
        if unsafe_path(path) or excluded(path):
            out.append(finding("RULE_PRIVATE_EVIDENCE_TRACKED", path, None, "LOCAL"))
            continue
        out.extend(classify_text(path, path))
        try:
            data = reader()
            if isinstance(data, VerifiedDeletion):
                # checked_patch proves every '-' line, byte for byte. Scan the payload
                # without its diff marker (which can hide a match) AND the header.
                verified.append(dict(path=safe_path(path), origin=data.origin,
                                     patchBytes=len(data.patch), beforeBytes=len(data.data)))
                texts.append((path, data.patch.split(b"\n@@ ", 1)[0].decode()))
                data = data.data
        except (OSError, RuntimeError, KeyError, ValueError, TypeError, AttributeError):
            out.append(finding("RULE_UNREADABLE", path, None, "LOCAL"))
            continue
        if len(data) > FILE_LIMIT:
            out.append(finding("RULE_FILE_SIZE_REVIEW_REQUIRED", path, None, "LOCAL"))
            continue
        text = None if archive(path, data) else decode(data)
        if text is not None and data.startswith((b"\xff\xfe", b"\xfe\xff")):
            out.extend(classify_text(strings(data), path, allow))
        meta.append(dict(path=safe_path(path), bytes=len(data), text=text is not None))
        if text is not None:
            texts.append((path, text))
        else:
            binaries += 1
            out.extend(binary_review(data, path, allow))
    known = discover_identifiers(t for _, t in texts)
    for path, text in texts:
        out.extend(classify_text(text, path, allow, known))
    for path, _ in records:
        if any(v.casefold() in path.casefold() for v in known):
            out.append(finding("RULE_PERSONAL_FILENAME", "<REDACTED_FILENAME>", None, "ACCOUNT"))
    for item in out + meta + verified:
        for field in ("path", "entry"):
            if any(v.casefold() in item.get(field, "").casefold() for v in known):
                item[field] = "<PERSONAL_PATH>"
    return dict(files=len(records), binaryFiles=binaries, findings=out,
                blocking=sum(v["blocking"] for v in out), inventory=meta, verifiedDeletions=verified)


PLAN = "tools/privacy_guard_deletions.json"


def sha256(b):
    return hashlib.sha256(b).hexdigest()


def entries(repo, *args):
    return set(git(repo, *args, "-z").decode("utf-8").split("\0")) - {""}


def index_bytes(repo, path):
    if unsafe_path(path) or sensitive(path) or excluded(path):
        raise RuntimeError("invalid index path")
    raw = git(repo, "ls-files", "--stage", "-z", "--", path)
    m = re.fullmatch(rb"100(?:644|755) ([0-9a-f]{40}|[0-9a-f]{64}) 0\t" +
                     re.escape(path.encode()) + rb"\0", raw)
    if not m:
        raise RuntimeError("not a regular, unambiguous stage-zero blob")
    return git(repo, "cat-file", "blob", m[1].decode())



class VerifiedDeletion:
    """Every removed line must be recoverable, including a missing final LF."""

    def __init__(self, data, patch, origin):
        self.data = data
        self.patch = patch
        self.origin = origin


def checked_patch(path, mode, oid, data, patch):
    if not data:
        raise RuntimeError("manual review required")
    p = path.encode()
    lines = data.split(b"\n")
    if data.endswith(b"\n"):
        lines.pop()
    count = b"" if len(lines) == 1 else b"," + str(len(lines)).encode()
    header = [b"diff --git a/" + p + b" b/" + p, b"deleted file mode " + mode,
              b"index " + oid + b".." + b"0" * len(oid), b"--- a/" + p,
              b"+++ /dev/null", b"@@ -1" + count + b" +0,0 @@"]
    expected = b"\n".join(header) + b"\n" + b"".join(b"-" + line + b"\n" for line in lines)
    if not data.endswith(b"\n"):
        expected += b"\\ No newline at end of file\n"
    if patch != expected:
        raise RuntimeError("different or incomplete deletion patch")


def verify_deletion(repo, path, staged, plan):
    # Called only on lstat ENOENT or a staged deletion. Never fallback for EACCES.
    if unsafe_path(path) or sensitive(path) or excluded(path):
        raise RuntimeError("unsafe deletion")
    try:
        local_path(repo, path)
    except FileNotFoundError:
        pass
    else:
        raise RuntimeError("file still present")
    origin = git(repo, "rev-parse", "--verify", "HEAD").decode().strip()
    spec = plan.get("deletions", {}).get(path, {})
    witnesses = spec.get("successors")
    if (origin != plan.get("head") or not isinstance(witnesses, dict) or not witnesses
            or not spec.get("reason", "").strip()):
        raise RuntimeError("unreviewed deletion")
    row = git(repo, "ls-tree", "-z", "HEAD", "--", path)
    m = re.fullmatch(rb"(100(?:644|755)) blob ([a-f0-9]{40}|[a-f0-9]{64})\t" +
                     re.escape(path.encode()) + rb"\0", row)
    if not m:
        raise RuntimeError("invalid base")
    mode, oid = m.groups()
    idx = git(repo, "ls-files", "--stage", "-z", "--", path)
    if staged:
        if idx:
            raise RuntimeError("staged path still indexed")
    else:
        label = git(repo, "ls-files", "-v", "-z", "--", path)
        deleted = git(repo, "ls-files", "--deleted", "-z", "--", path)
        if (idx != mode + b" " + oid + b" 0\t" + path.encode() + b"\0"
                or label != b"H " + path.encode() + b"\0"
                or deleted != path.encode() + b"\0"):
            raise RuntimeError("unverified working tree deletion")
    old = git(repo, "cat-file", "blob", oid.decode())
    if spec.get("sha256") != sha256(old):
        raise RuntimeError("different prior file")
    diff = git(repo, "diff", *(["--cached"] if staged else []), "--no-ext-diff", "--no-textconv",
               "--no-renames", "--full-index", "--no-color", "--no-indent-heuristic",
               "--src-prefix=a/", "--dst-prefix=b/", "--text", "--", path)
    checked_patch(path, mode, oid, old, diff)
    for other, expected in witnesses.items():
        actual = index_bytes(repo, other) if staged else local_bytes(repo, other)
        if not actual or sha256(actual) != expected:
            raise RuntimeError("different successor")
    return VerifiedDeletion(old, diff, "index" if staged else "worktree")


def working_records(repo, mode, path=None):
    def staged_names():
        return entries(repo, "diff", "--cached", "--no-ext-diff", "--no-textconv",
                       "--no-renames", "--name-only", "--diff-filter=D")

    removed = staged_names()
    if mode == "staged":
        names = entries(repo, "diff", "--cached", "--no-ext-diff", "--no-textconv",
                        "--no-renames", "--name-only")
    elif mode == "tracked":
        names = entries(repo, "ls-files") | removed
    else:
        names = entries(repo, "ls-files", "-co", "--exclude-standard") | removed
        if mode == "path":
            # Keep the original components, even if a link would resolve back inside.
            item = Path(path)
            if ".." in item.parts:
                raise RuntimeError("parent component")
            rel = item.absolute().relative_to(repo)
            if rel.parts:
                key = rel.as_posix()
                try:
                    folder = local_path(repo, key).is_dir()
                except FileNotFoundError:
                    folder = False
                if folder:
                    names = {n for n in names if n.startswith(key + "/")}
                else:
                    names = {key}
                if not names:
                    raise RuntimeError("empty or ignored input")

    pending = None
    indexed = None

    def deletion(n, staged):
        nonlocal pending, indexed
        if staged:
            if indexed is None:
                indexed = json.loads(index_bytes(repo, PLAN).decode("utf-8-sig"))
            return verify_deletion(repo, n, True, indexed)
        if pending is None:
            pending = load_optional(repo, PLAN)
        return verify_deletion(repo, n, False, pending)

    def reader(n):
        if n in removed:
            return deletion(n, True)
        if mode == "staged":
            return index_bytes(repo, n)
        try:
            return local_bytes(repo, n)
        except FileNotFoundError:
            return deletion(n, False)

    return [(n, lambda n=n: reader(n)) for n in sorted(names)]


def self_test():
    # Entirely synthetic values assembled at runtime, never reported.
    home='C:'+'/'+'Users/'+'SyntheticTester/docs.txt'
    pat='gh'+'p_'+'Z'*36
    key='s'+'k-'+'q'*40
    uuid='12345678-'+'1234-4123-8123-'+'123456789abc'
    cases=[('windows_home',home,True),
           ('windows_backslash',home.replace('/','\\'),True),
           ('unix_home','/home/'+'synthetic/docs',True),
           ('mac_home','/Users/'+'synthetic/docs',True),
           ('email','person'+'@'+'private.invalid',True),
           ('github_pat',pat,True),
           ('api_key',key,True),
           ('private_key','-----BEGIN '+'RSA PRIVATE KEY-----',True),
           ('player_uuid','authenticated Player UUID '+uuid,True),
           ('account','Minecraft account name: '+chr(96)+'SyntheticPlayer'+chr(96),True),
           ('assignment','password='+'NotARealPassword42',True),
           ('bearer','Bearer '+'abcdef'*5,True),
           ('aws','AK'+'IA'+'Z'*16,True),
           ('jwt','ey'+'J'+'A'*20+'.'+'B'*20+'.'+'C'*20,True),
           ('host','hostname'+'='+'synthetic-host',True),
           ('public_ip','server-ip='+'203'+'.0.113.42',True),
           ('localhost','http://localhost:25565',False),
           ('loopback','server-ip=127.0.0.1',False),
           ('bind_any','0.0.0.0',False),
           ('sha256','A'*64,False),
           ('synthetic_uuid','synthetic test-only UUID '+uuid,False),
           ('java_token','long token = nextSequence++;',False),
           ('public_url','https://github.com/public-project/sample-mod',False),
           ('mod_id','foodhealing',False),
           ('package','com.leva.foodhealing',False),
           ('placeholder','<USER_HOME>/Downloads',False),
           ('secret_placeholder','password=<REDACTED>',False),
           ('noreply','123+public'+'@'+'users.noreply.github.com',False),
           ('version','MOD version 1.20.1.47',False),
           ('substring','disk-file is not a credential',False)]
    results=[]
    cases.extend([('json_password',json.dumps({'pass'+'word':'SyntheticValue42'}),True),
                  ('json_token',json.dumps({'access'+'_token':'a'*40}),True),
                  ('hex_secret','api'+'_key='+'a'*64,True),
                  ('gpg_key','-----BEGIN '+'PGP PRIVATE KEY BLOCK-----',True),
                  ('basic_auth','Authorization'+': Basic '+'YWJjZGVmZ2hpamts',True),
                  ('unicode_home','/home/'+'検証用/sample.txt',True),
                  ('bare_account','Minecraft account'+': SyntheticPlayer',True),
                  ('regex_code_not_path','I:'+chr(92)+chr(34)+'Max Level',False),
                  ('internal_token_word','String accessToken; long sequenceToken = 12;',False)])
    cases.append(('unreviewed_test_label', 'synthetic test-only UUID '+uuid, True))
    for name,text,want in cases:
        approvals = {('fixture.txt',sha256(text.encode())):'this test only'} if name=='synthetic_uuid' else {}
        actual=any(v['blocking'] for v in classify_text(text,'fixture.txt',approvals))
        results.append(dict(case=name,passed=actual==want,expectedBlocking=want))
    calls=[]
    def never_read():calls.append(True);raise AssertionError('Sensitive content was read')
    result=scan_records([('.env',never_read),
           ('accounts.json',never_read),
           ('id_rsa',never_read)])
    results.append(dict(case='sensitive_files_never_read',passed=not calls and result['blocking']==3,expectedBlocking=True))
    # Output includes only rule/location metadata, never a credential fragment.
    report=json.dumps(classify_text(pat,'fixture.txt'))
    results.append(dict(case='no_match_echo',passed=pat not in report,expectedBlocking=True))
    identity='Synthetic'+'Player'
    records=[('docs/note.md',lambda:('Minecraft account name: '+chr(96)+identity+chr(96)).encode()),('docs/'+identity+'.md',lambda:b'ordinary text')]
    named=scan_records(records)
    results.append(dict(case='personal_filename_not_echoed',passed=identity not in json.dumps(named) and any(v['rule']=='RULE_PERSONAL_FILENAME' for v in named['findings']),expectedBlocking=True))
    return dict(mode='self-test',tests=len(results),passed=sum(v['passed'] for v in results),cases=results,blocking=sum(not v['passed'] for v in results))

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    group=parser.add_mutually_exclusive_group(required=True)
    for flag in ['tracked','staged','candidates','self-test']:group.add_argument('--'+flag,action='store_true')
    group.add_argument('--path')
    parser.add_argument('--json',action='store_true',help='Location-only JSON; never matched content')
    args=parser.parse_args()
    try:
        if args.self_test:result=self_test()
        else:
            repo=Path(git(Path.cwd(),'rev-parse','--show-toplevel').decode().strip()).resolve()
            mode='tracked' if args.tracked else 'staged' if args.staged else 'candidates' if args.candidates else 'path'
            allowed = read_allowlist(repo)
            if mode == 'staged' and allowed:
                key = 'tools/privacy_guard_allowlist.json'
                if key not in entries(repo, 'ls-files') or index_bytes(repo, key) != local_bytes(repo, key):
                    allowed = {}
            result = scan_records(working_records(repo, mode, args.path), allowed)
            result['mode'] = mode
        result['status']='PASS' if result['blocking']==0 else 'BLOCKED'
        if args.json:print(json.dumps(result,ensure_ascii=False,indent=2))
        else:
            print(f"privacy_guard: {result['status']} blocking={result['blocking']}")
            for v in result.get('findings',[]):
                if v['blocking']:print(f"{v['rule']} {v['path']}:{v['line']} {v['severity']}")
        return int(result['blocking']>0)
    except (RuntimeError, OSError, ValueError, KeyError, TypeError, AttributeError):
        failure = dict(status='BLOCKED', blocking=1, files=0, findings=[
            finding('RULE_SCOPE_OR_POLICY_UNREADABLE', '<INPUT>', None, 'LOCAL')])
        print(json.dumps(failure) if args.json else 'privacy_guard: BLOCKED, input/read failure')
        return 1

if __name__=='__main__':sys.exit(main())
