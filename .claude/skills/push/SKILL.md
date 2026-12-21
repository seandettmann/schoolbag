---
name: push
description: Verify, commit, push, watch CI and hand off. Only when Sean types /push.
---

1. Fetch `main`; fast-forward or rebase onto it.
2. Run `tools/check.sh` for what changed. Stop on a failure and report it.
3. Push any new art, mock-ups or stills to `schoolbag-art` first.
4. Commit (with the CHANGELOG bullet, per CLAUDE.md) and push to `main`.
5. Watch the workflows for that commit: `gh api "repos/seandettmann/schoolbag/actions/runs?head_sha=$(git rev-parse HEAD)" -q '.workflow_runs[] | [.name,.status,.conclusion] | @tsv'`. A docs-only push starts none.
6. Do what `/handoff` does.
7. Report the commit, the CI result and what is still unpublished. Publish no APK and upload no mod.
