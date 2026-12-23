"""Check the local build references without network access or credentials."""
import argparse
import hashlib
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
WRAPPER = "gradle/wrapper/gradle-wrapper.jar"
WRAPPER_SHA = "33ad4583fd7ee156f533778736fa1b4940bd83b433934d1cc4e9f608e99a6a89"

def sha(p):
    with p.open('rb') as f:
        return hashlib.sha256(f.read()).hexdigest()

def check():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--wrapper", type=Path, help="Existing official 7.1.1 wrapper JAR. Does not select the distribution.")
    args = parser.parse_args()
    wrapper = ROOT / WRAPPER
    if args.wrapper is not None:
        if args.wrapper.is_symlink() or not args.wrapper.is_file() or sha(args.wrapper) != WRAPPER_SHA:
            print("Rejected wrapper file. See BUILD.md.")
            return 1
        if not wrapper.exists():
            if any(p.is_symlink() for p in (wrapper, wrapper.parent, wrapper.parent.parent)) or ROOT not in wrapper.resolve().parents:
                print("Unexpected wrapper path.")
                return 1
            with wrapper.open("xb") as w:
                w.write(args.wrapper.read_bytes())
    inputs = {WRAPPER: WRAPPER_SHA}
    for line in (ROOT / "build-inputs.sha256").read_text("utf-8").splitlines():
        h, name = line.split("  ", 1)
        if "/" in name or "\\" in name or not name.endswith(".jar") or len(h) != 64:
            raise ValueError("Invalid compile input manifest")
        inputs["libs/" + name] = h
    if len(inputs) != 12:
        raise ValueError("Incomplete compile input manifest")
    wrong = []
    for name, h in inputs.items():
        p = ROOT / name
        if p.is_symlink() or not p.is_file() or ROOT not in p.resolve().parents or sha(p) != h:
            wrong.append(name)
    for name in wrong:
        print("Missing or SHA-256 differs", name)
    if not wrong:
        print("OK. Wrapper and 11 compile references match.")
    return int(bool(wrong))

if __name__ == "__main__":
    sys.exit(check())
