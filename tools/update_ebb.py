#!/usr/bin/env python3
"""Vendors Enhanced Boss Bars (EBB, by wofsauge, MIT) into the Schoolbag mod.

Usage (from anywhere): python3 -I tools/update_ebb.py [--ref <sha>]

Clones upstream into a fresh temp dir outside the repo, checks out the ref
(default: the sha in mod/schoolbag/vendor/ebb/UPSTREAM), applies any
tools/ebb_patches/*.patch (none, by design: vendored files are never edited),
then replaces
  mod/schoolbag/vendor/ebb/                         (the Lua, LICENSE, credits, README)
  mod/schoolbag/resources/gfx/ui/schoolbag_ebb/     (bosshp_icons/ and bosshp_bars/)
and writes UPSTREAM and mod/schoolbag/THIRD_PARTY_NOTICES.txt.
It exits non-zero if an anchor the mod's adapter relies on has moved.
A second run at the same ref changes nothing.

tests/check_vendor.py imports this module for the shared reference check.
"""
import argparse, datetime, glob, hashlib, os, posixpath, re, shutil, subprocess, sys, tempfile

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MOD = os.path.join(REPO, "mod", "schoolbag")
VENDOR = os.path.join(MOD, "vendor", "ebb")
GFX = os.path.join(MOD, "resources", "gfx", "ui", "schoolbag_ebb")
PATCHES = os.path.join(REPO, "tools", "ebb_patches")
UPSTREAM_FILE = os.path.join(VENDOR, "UPSTREAM")
NOTICES = os.path.join(MOD, "THIRD_PARTY_NOTICES.txt")
URL = "https://github.com/Wofsauge/Enhanced-Boss-Bars"

LUA_FILES = ["main.lua", "config.lua", "bossbar_data.lua", "mcm.lua"]
DOC_FILES = ["LICENSE", "credits.txt", "README.md"]
# upstream path (relative to its root) -> destination under GFX
TREES = {"resources/gfx/ui/bosshp_icons": "bosshp_icons", "resources/gfx/ui/bosshp_bars": "bosshp_bars"}

# Left out of the import, with the reason (written to UPSTREAM).
EXCLUDE = {
    "resources/gfx/ui/ui_bosshealthbar.png": "blank override of the game's boss bar sheet; would hide the vanilla bar even with the HUD showing",
    "resources/gfx/ui/ui_bosshealthbar_mini.png": "blank override of the game's boss bar sheet; would hide the vanilla bar even with the HUD showing",
    "resources/gfx/ui/ui_bosshealthbar_static.png": "blank override of the game's boss bar sheet; would hide the vanilla bar even with the HUD showing",
    "resources/gfx/ui/ui_bosshealthbar_stone.png": "blank override of the game's boss bar sheet; would hide the vanilla bar even with the HUD showing",
    "resources/gfx/ui/bosshp_icons/boss.png": "contains game pixels (pixel match against the game's UI sheets)",
    "resources/gfx/ui/bosshp_icons/miniboss.png": "contains game pixels (pixel match against the game's UI sheets)",
    "resources/gfx/ui/bosshp_icons/altpath/great_gideon.png": "contains game pixels (pixel match against the game's UI sheets)",
    "resources/gfx/ui/bosshp_bars/bossbar_design1(serious max).png": "other artist's work, not covered by the MIT licence; wofsauge asked us to keep it out (issue #34, Dec 19 2026)",
    "resources/gfx/ui/bosshp_bars/bossbar_design2(Spyro).png": "other artist's work, not covered by the MIT licence; wofsauge asked us to keep it out (issue #34, Dec 19 2026)",
    "resources/gfx/ui/bosshp_bars/bossbar_design3(Hesitant Hatterene).png": "other artist's work, not covered by the MIT licence; wofsauge asked us to keep it out (issue #34, Dec 19 2026)",
    "resources/gfx/ui/bosshp_bars/bossbar_design4(TheSavageHybrid).png": "other artist's work, not covered by the MIT licence; wofsauge asked us to keep it out (issue #34, Dec 19 2026)",
    "resources/gfx/ui/bosshp_icons/agnry_faic.png": "other artist's work, not covered by the MIT licence; wofsauge asked us to keep it out (issue #34, Dec 19 2026)",
    "resources/gfx/ui/bosshp_icons/agnry_faic_miniboss.png": "other artist's work, not covered by the MIT licence; wofsauge asked us to keep it out (issue #34, Dec 19 2026)",
}
# Not shipped (never copied, so not "excluded" files): metadata.xml, *.ipynb, .gitignore

# Files of ours that are shipped as the excluded icons' stand-ins live in T105; here the
# shipped tree must simply not hold them.
EXCLUDED_SHIPPED = [  # paths relative to GFX
    "bosshp_icons/boss.png", "bosshp_icons/miniboss.png", "bosshp_icons/altpath/great_gideon.png",
]
EXCLUDED_BASENAME_PREFIX = "ui_bosshealthbar"  # no file with this name anywhere in the mod

# Known references that do not resolve in the shipped tree. (referrer relative to MOD, reference as written)
ALLOW_DANGLING = {
    # upstream bug: resolves to gfx/ui/custom_bosshp_default.png, which upstream does not have either
    ("vendor/ebb/..anm2:default_overlay", "..\\custom_bosshp_default.png"),
}
# gfx references whose target is excluded; T105 redirects them in our adapter.
# Other artists' designs and icons wofsauge asked us to leave out; the vendored Lua still names them
# (style list entries nobody can select in our build, see the adapter), so they may dangle.
NOT_MIT = ["bosshp_bars/bossbar_design1(serious max).png", "bosshp_bars/bossbar_design2(Spyro).png", "bosshp_bars/bossbar_design3(Hesitant Hatterene).png", "bosshp_bars/bossbar_design4(TheSavageHybrid).png", "bosshp_icons/agnry_faic.png", "bosshp_icons/agnry_faic_miniboss.png"]
ALLOW_EXCLUDED_TARGETS = set(EXCLUDED_SHIPPED) | set(NOT_MIT)
# Reference to a sheet owned by the game itself (never shipped); only in upstream's badload test, which T105 never calls.
ALLOW_GAME_SHEETS = {"gfx/ui/ui_bosshealthbar.png"}

# Colour-variant icons the Lua can name (bossColors suffix) that upstream itself does not ship.
ALLOW_UPSTREAM_MISSING = {
    "bosshp_icons/final/mausoleum_mom_blue.png", "bosshp_icons/final/mausoleum_mom_red.png",
    "bosshp_icons/chapter4/teratoma_small_grey.png",
}

EXPECTED_REQUIRES = {"config", "bossbar_data", "mcm", "json", "scripts.modconfig"}


# ---------------------------------------------------------------- shared reference check
def _lua_refs(vendor_dir):
    """(file, reference) for every gfx path the vendored Lua builds, as paths under the shipped tree
    ('bosshp_icons/...' / 'bosshp_bars/...') or ('game', 'gfx/...') for literal game paths."""
    refs = []
    base = {"path": "bosshp_icons/", "iconPath": "bosshp_icons/", "barPath": "bosshp_bars/"}
    for name in LUA_FILES:
        fp = os.path.join(vendor_dir, name)
        if not os.path.isfile(fp):
            continue
        text = open(fp, encoding="utf-8").read()
        last_sprite = None
        for line in text.splitlines():
            found = re.findall(r'\b(?:HPBars\.)?(path|iconPath|barPath)\s*\.\.\s*"([^"]+)"', line)
            for var, rel in found:
                if rel.endswith((".png", ".anm2")):
                    refs.append((name, base[var] + rel))
            sprites = [base[v] + r for v, r in found if r.endswith(".png")]
            if sprites:
                last_sprite = sprites[0]
            m = re.search(r"bossColors\s*=\s*\{([^}]*)\}", line)
            if m and last_sprite:  # icon variants: foo.png -> foo<suffix>.png
                for suffix in re.findall(r'"([^"]*)"', m.group(1)):
                    refs.append((name, last_sprite[:-4] + suffix + ".png"))
            for lit in re.findall(r'"(gfx/[^"]+\.(?:png|anm2))"', line):
                refs.append((name, "game:" + lit))
    return refs


def gfx_problems(vendor_dir=VENDOR, gfx_dir=GFX):
    """Returns (problems, allowed): problems are unresolved references nobody allowlisted;
    allowed are the references that were allowlisted, as (referrer, reference, why)."""
    problems, allowed = [], []

    def exists(rel):  # rel under the shipped tree
        return os.path.isfile(os.path.join(gfx_dir, *rel.split("/")))

    def judge(referrer, shown, rel):
        if exists(rel):
            return
        if rel in ALLOW_EXCLUDED_TARGETS:
            allowed.append((referrer, shown, "excluded icon (game pixels); T105 redirects it"))
        elif rel in ALLOW_UPSTREAM_MISSING:
            allowed.append((referrer, shown, "colour variant upstream does not ship either"))
        else:
            problems.append((referrer, shown))

    for name, ref in _lua_refs(vendor_dir):
        if ref.startswith("game:"):
            lit = ref[5:]
            if lit in ALLOW_GAME_SHEETS:
                allowed.append((name, lit, "game's own sheet, upstream's badload test (never called)"))
            else:
                problems.append((name, lit))
        else:
            judge(name, ref, ref)

    for root, _, files in os.walk(gfx_dir):
        for f in sorted(files):
            if not f.endswith(".anm2"):
                continue
            full = os.path.join(root, f)
            here = posixpath.dirname(os.path.relpath(full, gfx_dir).replace(os.sep, "/"))
            text = open(full, encoding="utf-8", errors="replace").read()
            for p in re.findall(r'<Spritesheet[^>]*\bPath="([^"]*)"', text):
                rel = posixpath.normpath(posixpath.join(here, p.replace("\\", "/")))
                referrer = os.path.relpath(full, MOD).replace(os.sep, "/")
                if rel.startswith("..") or not exists(rel):
                    if rel in ALLOW_EXCLUDED_TARGETS:
                        allowed.append((referrer, p, "excluded icon (game pixels); T105 redirects it"))
                    elif f == "default_overlay.anm2" and p == "..\\custom_bosshp_default.png":
                        allowed.append((referrer, p, "upstream's own dangling reference"))
                    else:
                        problems.append((referrer, p))
    return problems, allowed


# ---------------------------------------------------------------- import
def run(cmd, cwd=None):
    r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True)
    if r.returncode:
        sys.exit(f"update_ebb: {' '.join(cmd)} failed:\n{r.stdout}{r.stderr}")
    return r.stdout.strip()


def read_upstream():
    d = {}
    if os.path.isfile(UPSTREAM_FILE):
        for line in open(UPSTREAM_FILE, encoding="utf-8"):
            m = re.match(r"^([a-z_]+):\s*(.*)$", line)
            if m:
                d[m.group(1)] = m.group(2)
    return d


def fail(msg):
    sys.exit(f"update_ebb: ANCHOR LOST: {msg}")


def assert_anchors(src):
    main = open(os.path.join(src, "main.lua"), encoding="utf-8").read()
    if not re.search(r"^HPBars = RegisterMod\(", main, re.M):
        fail("the line `HPBars = RegisterMod(`")
    i, j = main.find('require("config")'), main.find('require("bossbar_data")')
    if i < 0 or j < 0 or i > j:
        fail('require("config") before require("bossbar_data")')
    if "HPBars.iconPath" not in main and not re.search(r"\biconPath\s*=", main):
        fail("HPBars.iconPath / iconPath =")
    if not re.search(r"^function HPBars:onRender\b", main, re.M):
        fail("function HPBars:onRender")

    luac = shutil.which("luac5.3") or shutil.which("luac")
    if not luac:
        sys.exit("update_ebb: luac5.3 is needed for the global-assignment check (apt install lua5.3)")
    for n in LUA_FILES:
        run([luac, "-p", os.path.join(src, n)])
        listing = run([luac, "-o", os.devnull, "-l", "-l", os.path.join(src, n)])
        names = set(re.findall(r'SETTABUP[^\n]*; _ENV "([^"]+)"', listing))
        extra = names - {"HPBars"}
        if extra:
            fail(f"{n} assigns new globals: {sorted(extra)}")

    reqs = set()
    for n in LUA_FILES:
        t = open(os.path.join(src, n), encoding="utf-8").read()
        reqs |= set(re.findall(r'\brequire\s*\(\s*"([^"]+)"', t))
        reqs |= set(re.findall(r'pcall\s*\(\s*require\s*,\s*"([^"]+)"', t))
    if reqs != EXPECTED_REQUIRES:
        fail(f"require names changed: now {sorted(reqs)}, expected {sorted(EXPECTED_REQUIRES)}")

    # REPENTOGON / StageAPI: only the render-hook choice at load time; every other mention sits inside a function body
    hook = re.search(
        r"^if REPENTOGON then\n\tHPBars:AddCallback\(ModCallbacks\.MC_HUD_RENDER, HPBars\.onRender\)\n"
        r"elseif StageAPI and StageAPI\.Loaded then\n\tStageAPI\.AddCallback\([^\n]*\)\n"
        r"else\n\tHPBars:AddCallback\(ModCallbacks\.MC_POST_RENDER, HPBars\.onRender\)\nend\n", main, re.M)
    if not hook:
        fail("the render-hook choice (if REPENTOGON / elseif StageAPI / else) near upstream L752")
    for n in LUA_FILES:
        t = open(os.path.join(src, n), encoding="utf-8").read()
        for k, line in enumerate(t.splitlines(), 1):
            if re.search(r"\b(REPENTOGON|StageAPI)\b", line):
                if n == "main.lua" and hook.start() <= len("\n".join(t.splitlines()[:k - 1])) + (1 if k > 1 else 0) < hook.end():
                    continue
                if not line.startswith("\t\t"):
                    fail(f"{n}:{k} uses REPENTOGON/StageAPI outside the render-hook choice and outside a function: {line.strip()}")


def build_notice(license_text):
    return (
        "Third-party notices\n"
        "===================\n\n"
        "Boss health bars: Enhanced Boss Bars by wofsauge (https://github.com/Wofsauge/Enhanced-Boss-Bars),\n"
        "sprites by Blind and Ferry. Used under the MIT licence below. Files under mod/schoolbag/vendor/ebb\n"
        "and mod/schoolbag/resources/gfx/ui/schoolbag_ebb come from it; see UPSTREAM there for the exact version.\n\n"
        "--------------------------------------------------------------------------------\n\n"
        + license_text.rstrip("\n") + "\n")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--ref", help="upstream commit sha (default: the one in UPSTREAM)")
    args = ap.parse_args()
    old = read_upstream()
    ref = args.ref or old.get("sha")
    if not ref or not re.fullmatch(r"[0-9a-f]{40}", ref):
        sys.exit("update_ebb: no --ref given and UPSTREAM has no 40-hex sha")

    tmp = tempfile.mkdtemp(prefix="ebb_import_")
    try:
        src = os.path.join(tmp, "repo")
        run(["git", "clone", "-q", URL, src])
        run(["git", "checkout", "-q", "--detach", ref], cwd=src)
        sha = run(["git", "rev-parse", "HEAD"], cwd=src)
        if sha != ref:
            sys.exit(f"update_ebb: checked out {sha}, wanted {ref}")
        commit_date = run(["git", "log", "-1", "--format=%cI"], cwd=src)

        for p in sorted(glob.glob(os.path.join(PATCHES, "*.patch"))):
            run(["git", "apply", "--check", p], cwd=src)
            run(["git", "apply", p], cwd=src)
            print(f"applied {os.path.basename(p)}")

        assert_anchors(src)

        for rel in EXCLUDE:
            fp = os.path.join(src, *rel.split("/"))
            if not os.path.isfile(fp):
                sys.exit(f"update_ebb: excluded file {rel} is not in upstream any more; review the EXCLUDE list")

        shutil.rmtree(VENDOR, ignore_errors=True)
        shutil.rmtree(GFX, ignore_errors=True)
        os.makedirs(VENDOR)
        for n in LUA_FILES + DOC_FILES:
            shutil.copyfile(os.path.join(src, n), os.path.join(VENDOR, n))
        for up, dest in TREES.items():
            top = os.path.join(src, *up.split("/"))
            for root, dirs, files in os.walk(top):
                dirs.sort()
                for f in sorted(files):
                    full = os.path.join(root, f)
                    rel_up = os.path.relpath(full, src).replace(os.sep, "/")
                    if rel_up in EXCLUDE:
                        continue
                    out = os.path.join(GFX, dest, os.path.relpath(full, top))
                    os.makedirs(os.path.dirname(out), exist_ok=True)
                    shutil.copyfile(full, out)

        license_bytes = open(os.path.join(VENDOR, "LICENSE"), "rb").read()
        license_text = license_bytes.decode("utf-8")
        if "Copyright (c) 2026 wofsauge" not in license_text or "MIT License" not in license_text:
            sys.exit("update_ebb: upstream LICENSE no longer reads MIT / Copyright (c) 2026 wofsauge; stop and look")
        with open(NOTICES, "w", encoding="utf-8", newline="\n") as fh:
            fh.write(build_notice(license_text))

        fetched = old.get("fetch_date") if old.get("sha") == sha and old.get("fetch_date") else \
            datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d")
        lines = [
            "# Written by tools/update_ebb.py. Do not edit; rerun the script.",
            f"url: {URL}",
            f"sha: {sha}",
            f"commit_date: {commit_date}",
            f"fetch_date: {fetched}",
            f"license_sha256: {hashlib.sha256(license_bytes).hexdigest()}",
            "patches: none (vendored files are never edited)",
            "not_shipped: metadata.xml, iconOffsetGenerator.ipynb, .gitignore",
            "excluded:",
        ] + [f"  - {k}: {v}" for k, v in EXCLUDE.items()]
        with open(UPSTREAM_FILE, "w", encoding="utf-8", newline="\n") as fh:
            fh.write("\n".join(lines) + "\n")

        problems, allowed = gfx_problems()
        for a in allowed:
            print(f"allowed: {a[0]} -> {a[1]} ({a[2]})")
        if problems:
            for pr in problems:
                print(f"UNRESOLVED: {pr[0]} -> {pr[1]}")
            sys.exit("update_ebb: gfx references that resolve nowhere (see above)")
        n = sum(len(f) for _, _, f in os.walk(GFX))
        print(f"vendored {sha[:12]}: {n} files under schoolbag_ebb, {len(LUA_FILES + DOC_FILES)} under vendor/ebb")
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


if __name__ == "__main__":
    main()
