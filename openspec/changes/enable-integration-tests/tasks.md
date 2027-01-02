# Tasks

## 1. Authentication as the first request

- [ ] 1.1 Send capabilities and media configuration with required authentication; verify with unit tests of a client that has not logged in, blocking and asynchronous
- [ ] 1.2 Build the authentication headers before every `userId()` use in `core.internal`; verify with unit tests for a filter, account data, a room tag and the push operation

## 2. Wire forms

- [ ] 2.1 Read `m.upload.size`; verify with a codec TCK case passing on every codec
- [ ] 2.2 Accept room IDs without a server name in `RoomIdOrAlias`; verify with model unit tests, aliases still requiring a server name
- [ ] 2.3 Make `from` optional in `getMessages` and update its Javadoc; verify with a unit test of the query
- [ ] 2.4 Send the room keys of all rooms under `rooms`; verify the request body in a unit test
- [ ] 2.5 Complete `event_fields` in `registerFilter` and document it; verify with unit tests (absent, partial, already complete)

## 3. Return types

- [ ] 3.1 Return `Map<String, Tag.TagInfo>` from `getRoomTags`, blocking and asynchronous; verify with unit tests and the asynchronous variant test
- [ ] 3.2 Return nothing from `updateKeyBackupVersion`, blocking and asynchronous; verify with a unit test answering `{}`

## 4. Integration tests and documentation

- [ ] 4.1 Remove `@Disabled` from the nine tests and adapt them to the new signatures; rewrite the TURN server reason as a server deviation; verify that `@Disabled` is found only there
- [ ] 4.2 Update `coverage/endpoints.txt` (entries to `tested`, defect list removed, TURN detail) and `matrix-test/README.md` if it states the old rule; verify the inventory test passes
- [ ] 4.3 Add the `CHANGELOG.md` entries, including the two breaking changes
- [ ] 4.4 Run `./mvnw clean verify`, `./mvnw compile javadoc:javadoc` and `./mvnw -Psynapse-integration -pl matrix-test -am verify` (Docker); all pass with only the TURN server test skipped among the new tests
