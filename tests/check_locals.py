"""Lua allows 200 local variables in one function, the file's main chunk included. Fails when a Lua file
of ours in mod/schoolbag/ (not vendor/) has room for fewer than MARGIN more at the end of that chunk.
The room is found by compiling temporary copies with extra `local` lines, using luac5.3 -p.

Usage (from the repo root): python3 tests/check_locals.py
"""
import os, re, subprocess, sys, tempfile

MARGIN = 10
LIMIT = 200
MOD = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "mod", "schoolbag")


def compiles(source, tmp):
    path = os.path.join(tmp, "copy.lua")
    with open(path, "wb") as f:
        f.write(source)
    r = subprocess.run(["luac5.3", "-p", path], capture_output=True, text=True)
    return r.returncode == 0, r.stderr.strip()


def room(source, tmp):
    """How many more locals fit at the end of the main chunk (before its own `return`, if it has one)."""
    ok, err = compiles(source, tmp)
    if not ok:
        raise ValueError(err)
    at = len(source)
    ok, err = compiles(source + b"\nlocal room_probe\n", tmp)
    if not ok and "<eof>" in err:  # the chunk ends in a `return`: the extra locals go before the last one
        at = [m.start() for m in re.finditer(rb"^return\b", source, re.M)][-1]
    low, high = 0, LIMIT  # low fits, high + 1 doesn't
    while low < high:
        mid = (low + high + 1) // 2
        extra = b"".join(b"local room_probe_%d\n" % i for i in range(mid))
        ok, err = compiles(source[:at] + b"\n" + extra + source[at:], tmp)
        if ok:
            low = mid
        elif "local variables" in err or "registers" in err or "too complex" in err:
            high = mid - 1
        else:  # anything else means the copy itself is wrong, not that the chunk is full
            raise ValueError(err)
    return low


def main():
    failed = 0
    with tempfile.TemporaryDirectory() as tmp:
        for folder, dirs, files in os.walk(MOD):
            dirs[:] = sorted(d for d in dirs if d != "vendor")
            for name in sorted(f for f in files if f.endswith(".lua")):
                path = os.path.join(folder, name)
                with open(path, "rb") as f:
                    source = f.read()
                shown = os.path.relpath(path, MOD)
                try:
                    n = room(source, tmp)
                except ValueError as e:
                    print(f"  FAIL {shown}: couldn't measure it: {e}")
                    failed += 1
                    continue
                ok = n >= MARGIN
                failed += not ok
                print(f"  {'ok  ' if ok else 'FAIL'} {shown}: room for {n} more locals in the main chunk"
                      + ("" if ok else f" (needs {MARGIN}; put new code in a function or file of its own)"))
    print("all ok" if not failed else f"{failed} failed")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
