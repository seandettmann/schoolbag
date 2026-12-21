---
name: modupload
description: Test and upload the mod to the Steam Workshop. Only when Sean types /modupload.
disable-model-invocation: true
---

1. Fetch `main`. Uncommitted or unpushed mod work means stop: `/push` comes first.
2. Run `tools/check.sh mod`. Stop on a failure.
3. Show the mod version (`mod/schoolbag/metadata.xml`) and the CHANGELOG notes for it, then start the upload (typing /modupload is the go-ahead): `gh api repos/seandettmann/schoolbag/actions/workflows/mod.yml/dispatches -f ref=main -f 'inputs[note]=<note>'`.
4. Find the run with `gh api "repos/seandettmann/schoolbag/actions/workflows/mod.yml/runs?event=workflow_dispatch&per_page=1" -q '.workflow_runs[0] | [.id,.head_sha,.created_at] | @tsv'` (check the time and commit are this one). Watch it. Report success only if the upload step passed. It never changes the item's visibility.
5. Update the mod version line in `CLAUDE.md` and `docs/state.md`, commit and push.
6. Remind Sean to untick and re-tick the mod in GameNative's Manage Workshop, then list its Thor tests.
