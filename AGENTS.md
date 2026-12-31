# Agent Instructions

## Agent skills

### Issue tracker

Before issue work, read and follow `docs/agents/issue-tracker.md`.

## Repository conventions

- For every new or changed feature, add or update the OpenSpec specs in `openspec/specs/` and the TLA+ models in `docs/tla/` in the same commit as the code.
- When requirements or scenarios in `openspec/specs/` change, review their TLA+ coverage even if the headings stay the same. Update `docs/tla/coverage.md` and any affected models, proofs, and conformance tests in the same commit. Explain exclusions in the coverage table.
- Before committing requirement changes, run `python3 docs/tla/coverage.py`, `python3 docs/tla/proofs.py`, and `python3 docs/tla/check_replay.py`.
- Write log message templates as fragments, not sentences.
- Log significant actions, especially calls to remote systems. Include the operation and target. On failure, log the cause and relevant diagnostic details, even when a retry or fallback succeeds.
- Write plain, descriptive commit subjects without Conventional Commits prefixes such as `feat:` or `fix:`.
