## 1. Tests first

- [x] 1.1 Add codec contract tests in `matrix-tck` for the spec scenarios; check they fail for all four codecs.
- [x] 1.2 Add an event mapper test in `matrix-core` for `m.push_rules` content with actions, including historical ones.

## 2. Implementation

- [x] 2.1 Write the scalar unions and push actions in `ModelJsonMapper.toJsonValue`.
- [x] 2.2 Read push actions and drop the historical ones in `ModelJsonMapper`, `AbstractNeutralJsonCodec` and `RawEventContentConverter`.
- [x] 2.3 Update the expectations that depend on the old forms (`record-shapes.properties`, corpus and unit tests).
- [x] 2.4 Keep the trailing slash of a path template in `UriBuilder`, with a unit test.

## 3. Verification and documentation

- [x] 3.1 Add a Synapse integration test: set a push rule and its actions, read them back, read all push rules.
- [x] 3.2 Update `shared-json-model-mapping.md` and `CHANGELOG.md`.
- [x] 3.3 Run `./mvnw clean verify`, the Javadoc check and `./mvnw -pl matrix-test -am -P synapse-integration test`.
