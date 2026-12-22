# Calendar Notifier

This repository currently contains project tooling only. APKs stay local and are ignored by Git.

## Local checks

Use the Node.js version in `.node-version`. Run `npm ci`, then `npm run validate:openspec`.
Run `actionlint` to check GitHub Actions workflows.

## GitHub Actions

CI validates OpenSpec on pull requests, pushes to `main` and `renovate/**`, and manual runs.
After a successful push build on `main`, CI creates a GitHub release with a commit-based changelog.
The tag is `0.<CI run number>.0`. Releases contain no APK.
