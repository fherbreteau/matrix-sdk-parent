## 1. Tests first

- [ ] 1.1 Add TCK cases (run by all four codecs) for decoding and serializing every affected record, the omission of absent keys, the other spellings and `get_login_token`; check that they fail
- [ ] 1.2 Add event mapper cases in `matrix-core`, and update the `mTz` and `mTopic` assertions of `ModelJsonMapperTest`

## 2. Implementation

- [ ] 2.1 Add the `m` prefix rule and `wireName(Class, String)` to `ModelJsonMapper`, with Javadoc
- [ ] 2.2 Skip the Java name fallback for `m.` keys and omit absent `m.` components
- [ ] 2.3 Make `RawEventContentConverter` use the shared rule
- [ ] 2.4 Search the codec modules for any other naming rule

## 3. Documentation

- [ ] 3.1 Add the `CHANGELOG.md` entry and update the architecture notes on model mapping
- [ ] 3.2 After pull request #76 is merged, rebase and remove the warning in `custom-events.md` and the related sentence in `unstable-features.md`

## 4. Verification

- [ ] 4.1 `./mvnw spotless:apply`, `./mvnw clean verify`, `./mvnw compile javadoc:javadoc`
- [ ] 4.2 `openspec validate fix-m-prefixed-wire-names --strict`
