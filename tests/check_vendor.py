"""Checks the vendored Enhanced Boss Bars (see tools/update_ebb.py and mod/schoolbag/vendor/ebb/UPSTREAM).

Usage (from the repo root): python3 -I tests/check_vendor.py
"""
import os, re, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "tools"))
import update_ebb as U

failures = []


def check(cond, msg):
    print(("  ok   " if cond else "  FAIL ") + msg)
    if not cond:
        failures.append(msg)


def norm(t):
    return t.replace("\r\n", "\n").strip()


lic_path = os.path.join(U.VENDOR, "LICENSE")
lic = open(lic_path, encoding="utf-8").read() if os.path.isfile(lic_path) else ""
check(bool(lic), "vendor/ebb/LICENSE exists")
check("MIT License" in lic and "Copyright (c) 2026 wofsauge" in lic and "Permission is hereby granted" in lic,
      'LICENSE holds the MIT text with "Copyright (c) 2026 wofsauge"')

notice = open(U.NOTICES, encoding="utf-8").read() if os.path.isfile(U.NOTICES) else ""
check(bool(notice), "THIRD_PARTY_NOTICES.txt exists")
check(bool(lic) and norm(lic) in norm(notice) and "Copyright (c) 2026 wofsauge" in notice and "wofsauge" in notice.split("MIT License")[0],
      "the notices hold a credit line and the full MIT text verbatim")

up = U.read_upstream()
check(re.fullmatch(r"[0-9a-f]{40}", up.get("sha", "")) is not None, "UPSTREAM has a 40-hex sha")

problems, allowed = U.gfx_problems()
check(not problems, "every gfx reference resolves in the shipped tree" + ("" if not problems else f" (unresolved: {problems})"))
print(f"       ({len(allowed)} allowlisted references)")

# no excluded file anywhere in the mod
bad = []
for root, _, files in os.walk(U.MOD):
    for f in files:
        full = os.path.join(root, f)
        rel = os.path.relpath(full, U.GFX).replace(os.sep, "/")
        if f.startswith(U.EXCLUDED_BASENAME_PREFIX) or rel in U.EXCLUDED_SHIPPED or rel in U.NOT_MIT:
            bad.append(os.path.relpath(full, U.REPO))
check(not bad, "no excluded filename is present" + ("" if not bad else f" ({bad})"))

# every PNG is under schoolbag_ebb or is one of Schoolbag's own (there are none under mod/schoolbag)
SCHOOLBAG_PNGS = set()  # paths relative to mod/schoolbag
stray = []
for root, _, files in os.walk(U.MOD):
    for f in files:
        if f.lower().endswith(".png"):
            full = os.path.join(root, f)
            inside = os.path.commonpath([full, U.GFX]) == U.GFX
            if not inside and os.path.relpath(full, U.MOD).replace(os.sep, "/") not in SCHOOLBAG_PNGS:
                stray.append(os.path.relpath(full, U.REPO))
check(not stray, "every PNG is inside resources/gfx/ui/schoolbag_ebb/ or a known Schoolbag file" + ("" if not stray else f" ({stray})"))

print("all ok" if not failures else f"{len(failures)} failed")
sys.exit(1 if failures else 0)
