---
name: release
description: Publish a verified stable app release, marked latest. Only when Sean types /release.
disable-model-invocation: true
---

This publishes to everyone. Typing /release is not yet the yes.

1. Fetch `main`. Uncommitted or unpushed app work means stop: `/push` comes first.
2. Read `versionName` in `app/build.gradle`, that version's section of `CHANGELOG.md`, and `docs/thor-queue.md`. Run `tools/check.sh all`. Stop on a failure or anything skipped, and report it.
3. Find the newest test build's commit (`gh api repos/seandettmann/schoolbag/releases -q '[.[] | select(.prerelease)][0] | [.tag_name,.target_commitish] | @tsv'`), fetch it (`git fetch --depth=1 origin <sha>`) and compare `app/` there with `main`. If it differs, or there is no test build, say so plainly.
4. Do the docs pass (below).
5. Show Sean the docs changes, the version, the release notes, the untested Thor items and anything from step 3, including the mod version the notes say is needed and whether it is uploaded. Wait for a clear yes.
6. After the yes, commit and push the docs changes.
7. Start it: `gh api repos/seandettmann/schoolbag/actions/workflows/app.yml/dispatches -f ref=main -f 'inputs[task]=release'`.  Find the run with `gh api "repos/seandettmann/schoolbag/actions/workflows/app.yml/runs?event=workflow_dispatch&per_page=1" -q '.workflow_runs[0] | [.id,.head_sha,.created_at] | @tsv'` (check the time and commit are this one). Watch it to the end.
8. Check it with `gh api repos/seandettmann/schoolbag/releases/latest`: not a pre-release, APK attached.
9. Put the README's pictures on the new release straight away (until then the page shows holes): `gh api repos/seandettmann/schoolbag/actions/workflows/readme.yml/dispatches -f ref=main`. Watch the run, then check the release has every `schoolbag-*.png` the README names.
10. Update the app version line in `CLAUDE.md` and `docs/state.md`, commit and push. Report the link.

## Docs pass (every release, unasked)

- `ROADMAP.md`: update the Now / Next / Then line, take out everything this release ships, and check the rest against `docs/state.md`, `docs/thor-queue.md` and the open tickets.
- `README.md`: check every claim this version's CHANGELOG touches against the code. Keep it public-facing: no version numbers that go stale, no upload or login tooling.
- Pictures: `tools/readme_shots.py <art repo> <out>` draws them from the made-up runs in its `SHOTS`, played through the real mod. If this version changes a screen they show, run it and show Sean the pictures. Keep the runs realistic (item pools, stats, floor layout). At 1.0, replace the placeholders.

This releases the app only. The mod is `/modupload`.
