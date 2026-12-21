---
name: prerelease
description: Publish a verified test APK from main. Only when Sean types /prerelease.
---

1. Fetch `main`. If there is uncommitted or unpushed app work, say so and stop: `/push` comes first.
2. Start it: `gh api repos/seandettmann/schoolbag/actions/workflows/app.yml/dispatches -f ref=main -f 'inputs[task]=prerelease'` (REST, not `gh workflow run`).
3. Watch the run until it finishes. On failure, report the failing step and stop.
4. Check the pre-release exists (`gh api repos/seandettmann/schoolbag/releases -q '[.[] | select(.prerelease)][0] | [.tag_name,.target_commitish,.html_url] | @tsv'`) and that its APK is attached.
5. Report the link, the commit, and the tests in `docs/thor-queue.md` that apply to it.
