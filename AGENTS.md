# Agent Instructions

## Agent skills

### Issue tracker

Before issue work, read and follow `docs/agents/issue-tracker.md`.

## Repository conventions

- Write log message templates as fragments, not sentences.
- Log significant actions, especially calls to remote systems. Include the operation and target. On failure, log the cause and relevant diagnostic details, even when a retry or fallback succeeds.
- Write plain, descriptive commit subjects without Conventional Commits prefixes such as `feat:` or `fix:`.
