# Tasks

## 1. Validate domain evidence

- [x] 1.1 Review the SDK API and models capability against public API, model sources, tests, and sync architecture docs; record corrections in the spec and verify with `openspec validate retro-specify-project-domains`.
- [x] 1.2 Review the HTTP transports and JSON codecs capabilities against provider implementations, service registrations, lifecycle docs, and codec architecture docs; record corrections and verify with `openspec validate retro-specify-project-domains`.
- [x] 1.3 Review the compatibility/sync, testing/conformance, and documentation capabilities against code, tests, README, and architecture docs; record corrections and verify with `openspec validate retro-specify-project-domains`.

## 2. Validate and publish the baseline

- [x] 2.1 Run strict OpenSpec validation and resolve all errors and warnings, verifying `openspec validate retro-specify-project-domains --strict` succeeds.
- [x] 2.2 Archive the reviewed change into durable capability specs and verify the six capability specs appear under `openspec/specs/` with `openspec list --specs`.

## Workflow follow-up

- Review the durable specs after archival and adjust any status that implementation evidence or future work has changed.
