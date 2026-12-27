# Tasks

## 1. Setup

- [x] 1.1 Create `feat/add-custom-event-sending` from an up-to-date `main`; verify with `git status -sb`

## 2. Implementation

- [x] 2.1 Add `sendEvent` to `RoomManagement` with Javadoc and `@spec` reference (noting that a content of a state type not implementing `StateEventContent`, `UnknownEventContent` included, is sent as a timeline event that changes no state, and that state types belong to `sendState`), and implement it in `RoomManagementImpl`; verify with `./mvnw -pl matrix-core -am compile`
- [x] 2.2 Add tests in `RoomManagementImplTest` for a custom content, an unknown content, a state content (no request sent) and an error response; verify with `./mvnw -pl matrix-core -am test`

## 3. Documentation

- [x] 3.1 Document the method in `matrix-docs/docs/guide/rooms.md` and the custom events guide, and add a `CHANGELOG.md` line under `[Unreleased]`; verify the example compiles

## 4. Verification

- [x] 4.1 Run `./mvnw clean verify`, `./mvnw compile javadoc:javadoc` and `openspec validate add-custom-event-sending --strict`; all succeed

## Workflow follow-up

- Open a pull request linking this change, then archive it after review.
