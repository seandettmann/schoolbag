#!/usr/bin/env bash
# Runs Schoolbag's checks and prints only what fails.
#
#   tools/check.sh [app|mod|all] [art folder]
#
# The art folder defaults to app/src/main/assets/art, then ../schoolbag-art/art.
# Without art, the checks that need it are skipped and named. VERBOSE=1 prints
# every check's output. Needs javac and lua5.3 with lua-socket.
set -u
cd "$(dirname "$0")/.."

what=${1:-all}
art=${2:-}
case $what in app|mod|all) ;; *) echo "usage: tools/check.sh [app|mod|all] [art folder]" >&2; exit 2;; esac
if [ -z "$art" ]; then
    for d in app/src/main/assets/art ../schoolbag-art/art; do
        if [ -d "$d" ]; then art=$d; break; fi
    done
fi

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
passed=0
failed=()
skipped=()

run() { # name, command...
    local name=$1; shift
    if "$@" > "$tmp/log" 2>&1; then
        passed=$((passed + 1))
        if [ -n "${VERBOSE:-}" ]; then echo "== $name"; cat "$tmp/log"; fi
    else
        failed+=("$name")
        echo "== FAILED: $name"; tail -n 25 "$tmp/log"
    fi
}

mock() { # scenario, heartsOnTop
    python3 -c "import json, sys; sys.path.insert(0, 'tools'); import mock_server as m; s = m.scenario('$1'); s['mod']['heartsOnTop'] = $2; json.dump(s, open('$tmp/$1-$2.json', 'w'))"
    echo "$tmp/$1-$2.json"
}

java_check() { # class name, arguments...
    local name=$1; shift
    local pkg=
    grep -q '^package ' "app/dev/$name.java" && pkg=io.github.seandettmann.schoolbag.core.
    run "$name" java -cp "$tmp/classes" "$pkg$name" "$@"
}

app_checks() {
    mkdir -p "$tmp/classes"
    if ! javac -d "$tmp/classes" $(find app/src/main/java -path '*core*' -name '*.java') app/dev/*.java > "$tmp/log" 2>&1; then
        failed+=(javac); echo "== FAILED: javac"; tail -n 25 "$tmp/log"; return
    fi

    java_check StyleCheck app/src/main/java
    java_check GammaCheck
    java_check MapZoomCheck
    java_check MapMarksCheck
    java_check LoadCheck
    java_check LanguageCheck
    java_check WordsSendCheck
    java_check RestartKeyCheck

    if [ -z "$art" ]; then
        # their logic runs without the art; the drawn pages need it
        java_check ItemsCheck
        java_check NotesCheck
        java_check StatLogCheck
        skipped+=("checks that need the art"); return
    fi

    local normal hearts
    normal=$(mock normal False)
    hearts=$(mock normal True)
    mkdir -p "$tmp/mapclip"
    run map_clip_states python3 -I tools/map_clip_states.py "$tmp/mapclip"

    # TuckCheck times a search, which flakes on GitHub's runners, so CI leaves it out
    [ -z "${CI:-}" ] && java_check TuckCheck "$art"

    for c in WordInk LookFor Line Welcome Card Decals Doodle Drawings Passive Pools Spot Pockets Menu; do
        java_check "${c}Check" "$art"
    done
    for c in Christmas Items Notes StatLog NextGoal Backdrops Stats StatsColumn FloorFade RunFade Challenge GameOver Stack Tabs; do
        java_check "${c}Check" "$art" "$normal"
    done
    java_check TwinRowsCheck "$art" "$hearts"
    java_check InkCheck "$art" "$hearts"
    java_check LaunchFadeCheck "$art" "$hearts"
    java_check SwapCheck "$art" "$normal"
    java_check MapClipCheck "$art" "$tmp/mapclip"
}

mod_checks() {
    run check_workshop python3 tests/check_workshop.py
    run check_mod python3 tests/check_mod.py
    run check_vendor python3 -I tests/check_vendor.py
    run check_mock python3 tests/check_mock.py
    run check_locals python3 -I tests/check_locals.py
    local f
    for f in tests/check_*.lua; do
        run "$(basename "$f" .lua)" lua5.3 "$f"
    done
}

[ "$what" != mod ] && app_checks
[ "$what" != app ] && mod_checks

echo "$passed passed, ${#failed[@]} failed${failed[*]:+: ${failed[*]}}${skipped[*]:+ (skipped: ${skipped[*]})}"
[ ${#failed[@]} -eq 0 ]
