# Tasks

## 1. Descriptors

- [ ] 1.1 Add descriptors to the model and core, opening for reflection what codecs need; verify the existing tests pass.
- [ ] 1.2 Add `provides` declarations to every transport and codec, keeping `META-INF/services`; verify both discovery styles.
- [ ] 1.3 Add a module-path smoke test for each transport and codec pair, including an application record in a custom event; verify it passes.

## 2. Documentation

- [ ] 2.1 Document `requires` and the `opens` an application needs, update AGENTS.md and CHANGELOG; verify `./mvnw clean verify` and the Javadoc check pass.
