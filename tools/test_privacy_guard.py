#!/usr/bin/env python3
"""Read-only Git integration probes and synthetic safety regressions. No credentials, no network."""
import hashlib
import io
import json
from pathlib import Path
import stat
from types import SimpleNamespace
import unittest
from unittest.mock import patch
import zipfile

import privacy_guard as pg


def sha(data):
    return hashlib.sha256(data).hexdigest()


def bundle(*items):
    data = io.BytesIO()
    with zipfile.ZipFile(data, "w", zipfile.ZIP_DEFLATED) as archive:
        for name, content in items:
            archive.writestr(name, content)
    return data.getvalue()


def scan(data, path="fixture.txt", approved=None):
    return pg.scan_records([(path, lambda: data)], approved)


def ids(result):
    return {x["rule"] for x in result["findings"] if x["blocking"]}


class Guard(unittest.TestCase):
    fake = ("gh" + "p_" + "Z" * 36).encode()
    uuid = ("12345678-" + "1234-4123-8123-" + "123456789abc").encode()
    old = "src/Retired.java"
    successor = "src/Replacement.java"

    def test_original_cases(self):
        result = pg.self_test()
        self.assertGreaterEqual(result["tests"], 42)
        self.assertFalse(result["blocking"])

    def test_actual_tracked_and_new_files(self):
        here = Path(__file__).resolve().parents[1]
        tracked = dict(pg.working_records(here, "tracked"))
        self.assertIn("build.gradle", tracked)
        self.assertEqual(tracked["build.gradle"](), (here / "build.gradle").read_bytes())
        all_files = dict(pg.working_records(here, "candidates"))
        self.assertTrue(set(tracked) <= set(all_files))
        self.assertIn("tools/test_privacy_guard.py", all_files)
        self.assertEqual(all_files["tools/test_privacy_guard.py"](), Path(__file__).read_bytes())

    def test_real_reviewed_deletions_when_present(self):
        root = Path(__file__).resolve().parents[1]
        caps = pg.load_optional(root, pg.PLAN)
        removed = pg.entries(root, "ls-files", "--deleted")
        for path in sorted(removed & caps.get("deletions", {}).keys()):
            checked = pg.verify_deletion(root, path, False, caps)
            self.assertIsInstance(checked, pg.VerifiedDeletion)
            self.assertIn(b"+++ /dev/null\n", checked.patch)

    def test_untracked_input_is_read(self):
        def query(repo, *args):
            return {"new.txt"} if "-co" in args else set()
        with patch.object(pg, "entries", side_effect=query), patch.object(pg, "local_bytes", return_value=self.fake):
            self.assertFalse(pg.working_records(Path.cwd(), "tracked"))
            result = pg.scan_records(pg.working_records(Path.cwd(), "candidates"))
            self.assertIn("RULE_SECRET_SHAPE", ids(result))

    def test_inaccessible_is_not_a_deletion(self):
        with patch.object(pg, "entries", side_effect=[set(), {self.old}]), \
                patch.object(pg, "local_bytes", side_effect=PermissionError), \
                patch.object(pg, "verify_deletion") as verify:
            res = pg.scan_records(pg.working_records(Path.cwd(), "tracked"))
        self.assertIn("RULE_UNREADABLE", ids(res))
        verify.assert_not_called()

    def deletion(self, *, source=b"unused\n", changed="", staged=False):
        name = self.old.encode()
        oid = b"a" * 40
        checkout = b"replacement\n"
        base = "b" * 40
        row = b"100644 blob " + oid + b"\t" + name + b"\0"
        index = b"100644 " + oid + b" 0\t" + name + b"\0"
        spec = {"sha256": sha(source), "reason": "synthetic move",
                "successors": {self.successor: sha(checkout)}}
        plan = {"head": base, "deletions": {self.old: spec}}
        if changed == "missing":
            plan["deletions"].clear()
        if changed == "origin":
            plan["head"] = "c" * 40
        if changed == "blob":
            spec["sha256"] = "0" * 64
        if changed == "witness":
            spec["successors"][self.successor] = sha(b"other")
        diff = (b"diff --git a/" + name + b" b/" + name + b"\ndeleted file mode 100644\nindex "
                + oid + b".." + b"0" * 40 + b"\n--- a/" + name + b"\n+++ /dev/null\n@@ -1 +0,0 @@\n-"
                + source)
        if changed == "patch":
            diff = diff[:-2]

        def query(repo, *args):
            if args[0] == "rev-parse":
                return base.encode() + b"\n"
            if args[0] == "ls-tree":
                return row
            if args[0] == "ls-files":
                if "--stage" in args:
                    return b"" if staged else (index if changed != "index" else b"")
                if "-v" in args:
                    return (b"S " if changed == "skip" else b"H ") + name + b"\0"
                return b"" if changed == "partial" else name + b"\0"
            if args[0] == "cat-file":
                return source
            if args[0] == "diff":
                self.assertEqual("--cached" in args, staged)
                return diff
            self.fail("unexpected read")

        def read():
            return pg.verify_deletion(Path.cwd(), self.old, staged, plan)

        with patch.object(pg, "git", side_effect=query), \
                patch.object(pg, "local_path", side_effect=FileNotFoundError), \
                patch.object(pg, "local_bytes", return_value=checkout), \
                patch.object(pg, "index_bytes", return_value=checkout):
            return pg.scan_records([(self.old, read)])

    def test_reviewed_git_removal(self):
        for staged in (True, False):
            res = self.deletion(staged=staged)
            self.assertEqual(res["blocking"], 0)
            self.assertEqual(res["verifiedDeletions"][0]["origin"], "index" if staged else "worktree")

    def test_deleted_secret_still_blocks(self):
        for staged in (True, False):
            self.assertIn("RULE_SECRET_SHAPE", ids(self.deletion(source=self.fake+b"\n", staged=staged)))

    def test_unknown_missing(self):
        self.assertIn("RULE_UNREADABLE", ids(self.deletion(changed="missing")))

    def test_mismatched_proof_fails_closed(self):
        for change in ("witness", "origin", "index", "partial", "patch", "blob", "skip"):
            with self.subTest(change=change):
                self.assertIn("RULE_UNREADABLE", ids(self.deletion(changed=change)))

    def test_synthetic_credential_no_match_in_output(self):
        result = scan(self.fake)
        self.assertIn("RULE_SECRET_SHAPE", ids(result))
        self.assertNotIn(self.fake.decode(), json.dumps(result))

    def test_technical_uuid_requires_exact_path_and_line(self):
        value = b"modifier = " + self.uuid
        exact = {("src/key.txt", sha(value)): "owned modifier fixture"}
        self.assertFalse(ids(scan(value, "src/key.txt", exact)))
        self.assertTrue(ids(scan(value, "elsewhere/key.txt", exact)))
        self.assertTrue(ids(scan(value+b" changed", "src/key.txt", exact)))
        self.assertTrue(ids(scan(b"test-only UUID "+self.uuid)))

    def test_personal_uuid(self):
        self.assertIn("RULE_UUID_REVIEW_REQUIRED", ids(scan(b"Player UUID "+self.uuid)))

    def test_local_absolute_path(self):
        self.assertIn("RULE_LOCAL_ABSOLUTE", ids(scan(b"D" + b":\\" + b"temporary\\tool")))

    def test_nonpublic_email(self):
        self.assertIn("RULE_PERSONAL_EMAIL", ids(scan(b"test" + b"@" + b"private.invalid")))

    def test_sensitive_filename_never_opens(self):
        names = [".env", ".ssh/item", "accounts.json", "sub/id_rsa", "tokens.json"]
        blocked = pg.scan_records([(n, lambda: self.fail("read")) for n in names])
        self.assertEqual(len(names), blocked["blocking"])
        self.assertIn("RULE_SENSITIVE_ARCHIVE_ENTRY", ids(scan(bundle(("sub/.env", b"unused")))))

    def test_zip_in_jar_in_zip(self):
        member = bundle(("a.jar", bundle(("b.zip", bundle(("secret.txt", self.fake))))))
        r = scan(member)
        self.assertTrue(any(f.get("entry") == "a.jar!/b.zip!/secret.txt"
                            and f["rule"] == "RULE_SECRET_SHAPE" for f in r["findings"]))
        self.assertNotIn(self.fake.decode(), json.dumps(r))

    def test_nested_budget_keeps_top_level_siblings_visible(self):
        payload = bundle(("one.jar", bundle(("a.bin", b"x"*1000))), ("b.txt", self.fake))
        with patch.object(pg, "NESTED_LIMIT", 50):
            status = scan(payload)
            self.assertIn("RULE_BINARY_ENTRY_REVIEW_REQUIRED", ids(status))
            self.assertIn("RULE_SECRET_SHAPE", ids(status))

    def test_top_file_bound(self):
        with patch.object(pg, "FILE_LIMIT", 16):
            self.assertIn("RULE_FILE_SIZE_REVIEW_REQUIRED", ids(scan(b"x" * 17)))

    def test_size_limit(self):
        self.assertIn("RULE_BINARY_ENTRY_REVIEW_REQUIRED",
                      ids(scan(bundle(("large.bin", b"x" * (pg.ENTRY_LIMIT + 1))))))

    def test_corrupt_and_disguised_archive(self):
        for file, data in (("bad.jar", b"damaged"), ("a.bin", b"PKpartial"),
                           ("a.zip", bundle(("inner.zip", b"corrupt")))):
            self.assertIn("RULE_BINARY_REVIEW_REQUIRED", ids(scan(data, file)))

    def test_entry_identity_and_content(self):
        raw = b"\0" + self.uuid + b"\0"
        reviewed = {("class-sha256/src/x.class/" + sha(raw), sha(self.uuid)): "fixture class"}
        self.assertFalse(ids(scan(bundle(("src/x.class", raw)), "example.jar", reviewed)))
        self.assertTrue(ids(scan(bundle(("src/x.class", raw+b"changed")), "example.jar", reviewed)))
        self.assertTrue(ids(scan(bundle(("y/x.class", raw)), "example.jar", reviewed)))

    def test_colliding_names_and_escape(self):
        for n in ("Folder/ITEM", "../outside.txt", "/outside", "nul.txt", "other:x"):
            self.assertIn("RULE_UNSAFE_ARCHIVE_ENTRY", ids(scan(bundle(("folder/item", b"ok"), (n, b"x")))))

        # The Windows writer normalizes separators. Feed both raw ZIP headers.
        odd = bundle(("a~b", b"x")).replace(b"a~b", b"a\\b")
        self.assertIn("RULE_UNSAFE_ARCHIVE_ENTRY", ids(scan(odd)))

    def test_excessive_recursion_stops_with_a_block(self):
        data = bundle(("ok", b"unused"))
        for _ in range(pg.DEPTH_LIMIT + 1):
            data = bundle(("inner.zip", data))
        self.assertIn("RULE_ARCHIVE_DEPTH", ids(scan(data)))

    def test_out_of_scope_never_read(self):
        for item in ("../out", ".git/config", "logs/raw", "private/../../../file", "abc:stream"):
            self.assertTrue(ids(pg.scan_records([(item, lambda: self.fail("outside file opened"))])))
        with self.assertRaises(RuntimeError):
            pg.working_records(Path.cwd(), "path", "../escape")
        with patch.object(Path, "lstat", return_value=SimpleNamespace(st_mode=stat.S_IFLNK)):
            with self.assertRaises(RuntimeError):
                pg.local_path(Path.cwd(), "link/entry")

    def test_empty_index_scope(self):
        with patch.object(pg, "entries", return_value=set()):
            val = pg.scan_records(pg.working_records(Path.cwd(), "staged"))
            self.assertEqual((val["files"], val["blocking"]), (0, 0))

    def test_utf16_credential(self):
        self.assertIn("RULE_SECRET_SHAPE", ids(scan(self.fake.decode().encode("utf-16"))))

    def test_nonfinal_newline_and_crlf(self):
        oid = b"1" * 40
        header = (b"diff --git a/a b/a\ndeleted file mode 100644\nindex " + oid + b".." +
                  b"0" * 40 + b"\n--- a/a\n+++ /dev/null\n@@ -1,2 +0,0 @@\n")
        data = b"first\r\nlast"
        diff = header + b"-first\r\n-last\n\\ No newline at end of file\n"
        pg.checked_patch("a", b"100644", oid, data, diff)
        with self.assertRaises(RuntimeError):
            pg.checked_patch("a", b"100644", oid, data, diff.replace(b"\r", b""))


if __name__ == "__main__":
    unittest.main(verbosity=2)
