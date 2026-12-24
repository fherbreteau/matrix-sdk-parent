# Design

## Context

See [proposal.md](proposal.md) for motivation. Jackson 2 currently combines tree conversion and custom model mapping, uses heuristic handling for some scalar and timestamp types, and has a local canonical-style writer. Core now provides shared `JsonSerializationMode`/`CanonicalJsonWriter`, while other providers and the model TCK define the broader interoperability target. Model records intentionally remain serialization-library-independent.

## Goals / Non-Goals

**Goals:**
- Make Jackson 2 obey explicit shared codec/model contracts for strict mode, generic types, wire names, enum values, and numeric validation.
- Reduce avoidable memory overhead without changing raw ordered event content behavior.
- Add focused provider and shared TCK tests for every corrected boundary.

**Non-Goals:**
- Add Jackson annotations to `matrix-model`.
- Infer strictness from Java class/value shape.
- Silently coerce invalid numbers or unsupported generic shapes.

## Decisions

1. **Use the core serialization mode as the sole strictness signal.** Do not infer strict payload context from model classes, because identical Java values may appear in regular request and strict event/signed payloads.
2. **Route all `Type` handling through one explicit type resolver.** Support intended collection/map and parameterized record shapes using the same model mapping rules; reject unsupported `Type` variants clearly. A raw fallback risks returning the wrong runtime type or skipping wire conventions.
3. **Centralize stable enum wire values without serialization annotations.** Use a model-level SDK contract/metadata consumed consistently by codecs. Do not rely on `toString()` or constant-name transformations; avoid introducing a dependency in `matrix-model`.
4. **Precompute known wire-property names from the full model definition.** Extra-property capture excludes declared names even when absent. Apply numeric kind/integrality/range checks before target construction; scope `Instant` conversion to documented model fields and scalar-record rules to known identifiers.
5. **Optimize only ordinary typed paths first.** A direct typed reader may reduce the duplicated object graph, but retain the neutral-tree path for raw ordered event content and custom model mapping until equivalence is proven. Benchmark large `/sync` fixtures.
6. **Treat public record evolution as a project policy, not a codec workaround.** Compatibility tests and documentation should guide future changes; do not alter current record shape merely to resolve a review concern.

## Risks / Trade-offs

- [Central enum/wire metadata may affect public model APIs] → Assess source, binary, and serialization compatibility and introduce additive contracts where possible.
- [Direct typed decoding may diverge from custom mapping] → Gate adoption on corpus parity tests across all providers and preserve the current path for unsupported cases.
- [Stricter numeric conversion can reject previously coerced payloads] → Confirm Matrix field contracts and report failures through the codec exception hierarchy; do not silently retain lossy behavior.
- [Review findings include a benchmark-based performance concern] → Require a representative large fixture and compare peak allocation/heap behavior before claiming improvement.

## Migration Plan

Implement shared model/type contracts before provider-specific adoption where required. Keep model classes free of JSON-library annotations. Update Jackson 2 tests and the shared codec TCK; then compare all providers on the same fixtures. Any wire-affecting enum correction requires explicit compatibility review and release notes before changing published behavior.
