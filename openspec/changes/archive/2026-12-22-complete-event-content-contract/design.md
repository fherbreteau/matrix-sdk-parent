# Design

## Context

See [proposal.md](proposal.md) for motivation. `docs/architecture/event-content-typing.md` documents the accepted raw ordered map + `EventMapper` approach and implemented registry/writer/type mapping, while listing remaining wire-name, extra-property, invalid-content, and special dispatch gaps. `shared-json-model-mapping.md` marks Gson/JSON-B adoption and Sonar quality work as follow-up. This plan narrows implementation to those gaps, not already completed mechanics.

## Goals / Non-Goals

**Goals:**
- Complete consistent model mapping and event conversion across supported codecs without moving native parsing APIs into core.
- Preserve unknown/custom/redacted raw event content, ordering, and lazy conversion behavior.
- Make TCK cases authoritative for provider parity.

**Non-Goals:**
- Replace the accepted B' event-content architecture or eagerly decode every event.
- Redesign Canonical JSON, `TypeRef`, or general codec contracts already implemented.
- Add dependencies or serialization annotations to model/core.
- Implement local room state, redaction application, or E2EE decryption.

## Decisions

1. **Use `ModelJsonMapper` for shared model conventions only.** Providers retain native parsing and node/scalar semantics; update Gson/JSON-B adoption independently while proving parity through shared fixtures. Do not make core depend on a codec library.
2. **Preserve raw event content and convert only when requested.** Unknown event types and invalid known content become `UnknownEventContent`; empty redacted content is not logged as an unknown error; non-empty failures follow the accepted logging rule. Keep `EventMapper` registry immutable after client construction and reject duplicate registrations.
3. **Apply immutability at two boundaries.** When raw JSON trees or `UnknownEventContent` are exposed, recursively freeze maps/lists while preserving insertion order and nulls. When a raw tree becomes a recognized SDK or add-on model record, the model construction/conversion boundary makes defensive immutable copies of collection components recursively. Parser internals may use mutable temporary containers; collection wrappers are not the provider-level behavior contract.
4. **Close documented mapping gaps by auditing model metadata.** Include camelCase and punctuated wire names, flattened extra properties, explicit null versus absent behavior, prefix event mappings, discriminator fallback records, and spec-defined tolerant-value cases. Do not add arbitrary conversion heuristics.
5. **Keep shared TCK independent of provider internals.** Test ordered raw maps, event type conversion, unknown/invalid/redacted cases, extras, and custom event provider registration for each codec implementation.
6. **Separate quality-gate cleanup from behavioral claims.** Sonar duplication/coverage is a validation criterion for shared mapper adoption, not a reason to suppress rules or alter behavior.

## Risks / Trade-offs

- [More shared mapping may diverge from provider-native behavior] → Require cross-provider corpus/TCK parity and retain provider-specific adapters where semantics differ legitimately.
- [Unknown/invalid behavior can hide malformed content] → Keep raw values accessible and log only the accepted non-empty failure cases.
- [Registry extensions can collide or create startup failures] → Reject duplicates deterministically and test ServiceLoader contributions.
- [Large sync payloads amplify conversion cost] → Preserve lazy conversion and benchmark representative large fixtures before introducing caches or eager work.

## Migration Plan

No event-record API change is intended; this is a behavior-consistency completion. Update providers and shared TCK together, validate wire compatibility against current fixtures, and document any intentionally accepted conversion change. Keep Gson/JSON-B adoption as explicit provider tasks if their changes need independent review, but include them in parity completion before claiming all-provider consistency.
