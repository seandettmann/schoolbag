---
name: handoff
description: Update the project state without publishing. Only when Sean types /handoff.
---

1. Overwrite `docs/state.md`, under 40 lines: versions (released, main, uploaded mod), what just changed, what was actually verified, open problems, next step. No history and no secrets (the repo is public).
2. In `docs/thor-queue.md`, add new device tests and remove ones Sean has reported as passed. Update the ticket's status in `docs/tickets-0.4.md`.
3. Commit and push only those docs, which starts no build and publishes nothing. Leave any code changes uncommitted and say they exist.
