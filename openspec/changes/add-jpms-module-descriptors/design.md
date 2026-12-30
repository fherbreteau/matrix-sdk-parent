# Design

## Context

Root packages differ per module, so there is no split package. Codecs reflect on model records, on `core.internal.model` records and on application records.

## Goals / Non-Goals

**Goals:**

- Enforced `internal` boundary.

**Non-Goals:**

- `jlink` images when a third-party library is not modular.

## Decisions

### `opens core.internal.model` without qualification

It gives run-time reflection, not compile-time access, and keeps third-party codecs working. Alternative: qualified `opens` to the bundled codecs, which would exclude others.

### Keep `META-INF/services`

The class path still needs it.

### Compatibility

- Breaks existing code: Yes, for module-path code using `internal` packages.
- Breaks serialization: No.
- Breaks binary compatibility: No.
- Could be an extension: No.

## Risks / Trade-offs

- [A third-party library without a module name] → check `Automatic-Module-Name` for each provider first.
- [Reflection failures appear only at run time] → the module-path smoke test covers every pair.
