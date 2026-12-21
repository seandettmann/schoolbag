---
name: release
description: Publish a verified stable app release, marked latest. Only when Sean types /release.
---

This publishes to everyone. Typing /release is not yet the yes.

1. Fetch `main`. Uncommitted or unpushed app work means stop: `/push` comes first.
2. Read `versionName` in `app/build.gradle`, that version's section of `CHANGELOG.md`, and `docs/thor-queue.md`. Run `tools/check.sh all`.
3. Find the newest test build's commit (`gh api repos/seandettmann/schoolbag/releases -q '[.[] | select(.prerelease)][0] | [.tag_name,.target_commitish] | @tsv'`) fetch it (`git fetch --depth=1 origin <sha>`) and compare `app/` there with `main`. If it differs, or there is no test build, say so plainly.
4. Show Sean the version, the release notes, the untested Thor items and anything from step 3, including the mod version the notes say is needed and whether it is uploaded. Wait for a clear yes.
5. Start it: `gh api repos/seandettmann/schoolbag/actions/workflows/app.yml/dispatches -f ref=main -f 'inputs[task]=release'`. Watch it to the end.
6. Check it with `gh api repos/seandettmann/schoolbag/releases/latest`: not a pre-release, APK attached.
7. Update the app version line in `CLAUDE.md` and `docs/state.md`, commit and push. Report the link.

This releases the app only. The mod is `/modupload`.
