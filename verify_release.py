"""Check a local build against the Food Healing RPG 4.0.0 reference. Reads only."""
import argparse
import hashlib
import re
import struct
import sys
import zipfile
import zlib
from pathlib import Path

RELEASE_SHA = "2c9b31abc1293fa7763998536cb01780e778d7d54902990513e2708a0c2cd3c0"
PAYLOAD_SHA = "32107b19069b2e26ea91b566e6c650e6dc0903d133c7161da127e70a062b1919"
RELEASE_BYTES = 1265387
DIRECTORY_SHA = "f34aa1abf2f01bad55123900ac3b07c2ff4efc6eb91b678ecf3d2d1110841192"
LICENSE_SHA = "e8da859bcaf20a2b6677e6012520b0caa1cb608085c377d6addef6280e27966e"
NOTICE_SHA = "6dea56a211f8a2b0fdab053108fcdc1dedf1529915afb63b5dfb8168167687cb"
ICON_SHA = "dc9c402889f7de63596e5f4ea927f954e19abefd31f14057aaa117c0c52aadb3"
MANIFEST = "META-INF/MANIFEST.MF"


def payload(path):
    # Check the directory names separately. ZIP metadata is covered by --exact.
    digest = hashlib.sha256()
    with zipfile.ZipFile(path) as jar:
        items = jar.infolist()
        if len(items) != 781 or any(i.orig_filename != i.filename for i in items):
            raise ValueError("Unexpected entry count or invalid filename")
        if len(items) != len({i.filename.casefold() for i in items}):
            raise ValueError("Duplicate names")
        if sum(i.file_size for i in items) > 32 * 1024 * 1024:
            raise ValueError("Unexpected file size")
        files = [i for i in items if not i.is_dir()]
        directories = "\n".join(sorted(i.filename for i in items if i.is_dir())).encode("utf-8")
        if hashlib.sha256(directories).hexdigest() != DIRECTORY_SHA:
            raise ValueError("Unexpected directory names")
        if len(files) != 714 or sum(i.filename.endswith(".class") for i in files) != 634:
            raise ValueError("Unexpected class or file count")
        for info in sorted(items, key=lambda i: i.filename):
            data = jar.read(info)
            if info.is_dir():
                if data:
                    raise ValueError("Directory contains data")
                continue
            if info.filename == "assets/foodhealing/textures/mob_effect/guts.png" and hashlib.sha256(data).hexdigest() != ICON_SHA:
                raise ValueError("Unexpected Guts effect icon")
            if info.filename == "META-INF/LICENSE" and hashlib.sha256(data).hexdigest() != LICENSE_SHA:
                raise ValueError("MIT text differs")
            if info.filename == "META-INF/LICENSE-NOTICE.md" and hashlib.sha256(data).hexdigest() != NOTICE_SHA:
                raise ValueError("Rights notice differs")
            if info.filename == "META-INF/mods.toml" and data.splitlines().count(b'license="MIT"') != 1:
                raise ValueError("Unexpected license")
            if info.filename == MANIFEST:
                for key in (b"Implementation-Title", b"Implementation-Timestamp"):
                    pattern = rb"(?m)^" + key + rb": [^\r\n]+(?:\r?\n [^\r\n]*)*"
                    data, n = re.subn(pattern, key + b": <build>", data)
                    if n != 1:
                        raise ValueError("Missing or duplicate build field")
            name = info.filename.encode("utf-8")
            digest.update(struct.pack(">I", len(name)))
            digest.update(name)
            digest.update(hashlib.sha256(data).digest())
    return digest.hexdigest()


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("path", type=Path)
    ap.add_argument("--exact", action="store_true", help="Require identical ZIP bytes as well.")
    args = ap.parse_args()
    try:
        if args.path.stat().st_size > 32 * 1024 * 1024:
            raise ValueError("Unexpected archive size")
        raw = args.path.read_bytes()
        exact = len(raw) == RELEASE_BYTES and hashlib.sha256(raw).hexdigest() == RELEASE_SHA
        equivalent = payload(args.path) == PAYLOAD_SHA
    except (OSError, ValueError, RuntimeError, zipfile.BadZipFile, zlib.error, EOFError, struct.error) as error:
        print("Check failed", type(error).__name__)
        return 1
    print("Matching product payload", equivalent)
    print("Identical release bytes", exact)
    return 0 if equivalent and (exact or not args.exact) else 1


if __name__ == "__main__":
    sys.exit(main())
