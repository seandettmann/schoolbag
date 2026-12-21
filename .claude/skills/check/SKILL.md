---
name: check
description: Run the checks without committing. Only when Sean types /check.
---

1. See what changed: `git status --short` and `git diff --stat` against `origin/main`.
2. Run `tools/check.sh app`, `mod` or `all` to match (`all` if nothing changed). It needs the art from `schoolbag-art` for most app checks; if anything is skipped, say so.
3. For a visual change, also look at a `Render` still of the affected screen.
4. Report pass or fail. Change, commit and push nothing.
