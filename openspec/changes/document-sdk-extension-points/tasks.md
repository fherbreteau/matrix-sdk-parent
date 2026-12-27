# Tasks

## 1. Setup

- [ ] 1.1 Create `feat/document-sdk-extension-points` from an up-to-date `main`; verify with `git status -sb`

## 2. Verify behavior

- [ ] 2.1 From a temporary directory, register a state type, an account data type and a to-device type, then serialize and map them back with one codec; record the resulting JSON keys
- [ ] 2.2 Check that an `UnknownRoomMessage` with a custom `msgtype` and extra properties serializes to the expected JSON and maps back; document it only if it does

## 3. Guides

- [ ] 3.1 Rewrite `matrix-docs/docs/guide/custom-events.md` by kind of type (state, timeline, message type, account data, to-device), removing the instruction to implement `RoomMessage`; verify its examples compile
- [ ] 3.2 Write `matrix-docs/docs/guide/unstable-features.md` (unstable identifiers, extra properties, `unstableFeatures`, direct requests) and add it to `mkdocs.yml`; verify its examples compile

## 4. Corrections

- [ ] 4.1 Remove the compile-checked example claims from `matrix-docs/docs/index.md`, `matrix-docs/README.md`, `matrix-docs/mkdocs.yml` and `AGENTS.md`; verify with `grep`

## 5. Verification

- [ ] 5.1 Run `mkdocs build --strict` in `matrix-docs` and `openspec validate document-sdk-extension-points --strict`; both succeed

## Workflow follow-up

- Add a `CHANGELOG.md` line under `[Unreleased]`, then open a pull request linking this change.
- Archive the change after review.
