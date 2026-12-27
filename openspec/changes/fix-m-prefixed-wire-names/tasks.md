## 1. Tests first

- [x] 1.1 Add TCK cases (run by all four codecs) for decoding and serializing every affected record, the omission of absent keys, the other spellings `get_login_token` and an application record; check that the new ones fail
- [x] 1.2 Add event mapper cases in `matrix-core`

## 2. Implementation

- [x] 2.1 Add `wireName(Class, String)` to `ModelJsonMapper` with the SDK model rules, with Javadoc
- [x] 2.2 Skip the Java name fallback for `m.` keys and omit absent `m.` components
- [x] 2.3 Make `RawEventContentConverter` use the shared rule
- [x] 2.4 Search the codec modules for any other naming rule

## 3. Documentation

- [x] 3.1 Add the `CHANGELOG.md` entry and update the architecture notes on model mapping
- [x] 3.2 Remove the warning in `custom-events.md` and the related sentence in `unstable-features.md`

## 4. Verification

- [x] 4.1 `./mvnw spotless:apply`, `./mvnw clean verify`, `./mvnw compile javadoc:javadoc`
- [x] 4.2 `openspec validate fix-m-prefixed-wire-names --strict`
