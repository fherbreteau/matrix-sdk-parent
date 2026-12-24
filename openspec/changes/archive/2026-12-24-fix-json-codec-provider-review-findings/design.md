# Design

## Context

See [proposal.md](proposal.md) for motivation. Initially, the four providers converted values separately: Jackson 2/3 used `ModelJsonMapper` for common model conventions, while Gson and JSON-B retained provider-local model conversion. The shared codec TCK did not cover the review's specific cases. Gson used `List.copyOf`, which rejects null elements; JSON-B only accepted exact `List`/`Map` parameterized raw types and converted non-true JSON values to false for Boolean targets. Aligning the providers left near-identical conversion code in them, which led to one shared binding path.

## Goals / Non-Goals

**Goals:**
- Align Gson and JSON-B with shared observable model conversion semantics and TCK behavior.
- Reject malformed Boolean/enum inputs instead of silently accepting provider-specific coercions.
- Preserve JSON nulls while delegating collection immutability of recognized models to the model layer; expose raw JSON trees immutably without losing order/nulls.
- Remove the Gson Javadoc warning and confirm all provider Javadocs are warning-free.

**Non-Goals:**
- Change the accepted `TypeRef` API or the `JsonCodec` interface. `AbstractNeutralJsonCodec` is an additive public class, public because codec modules cannot use `internal` packages.
- Replace native JSON parsing/tree APIs with another provider library.
- Add serialization annotations or dependencies to `matrix-model` or `matrix-core`.

## Decisions

1. **Share one binding path.** `AbstractNeutralJsonCodec` in `matrix-core` implements the `JsonCodec` overloads and binds neutral JDK-only trees to Java types. All four providers extend it and keep native parsing and tree traversal. Jackson and Gson also keep a library fallback for classes with no shared rule; JSON-B rejects those. The shared TCK remains authoritative for observable parity.
2. **Implement the supported `TypeRef` shapes consistently.** Support the collection/map abstractions and nested/parameterized records expected by the shared contract; fail explicitly for unsupported or malformed types rather than passing through to provider defaults with different semantics.
3. **Validate JSON kinds before conversion.** Boxed `Boolean` accepts JSON null; primitive `boolean` rejects null; both accept only JSON true/false otherwise. Strings/numbers are rejected. Enum values use the exact stable wire token shared by all providers, without a JSON-B-only case-insensitive fallback.
4. **Keep parser containers temporary and let model construction own immutability.** Gson/JSON-B parsing must preserve JSON nulls and insertion order in mutable temporary lists/maps. When the SDK decodes or converts a recognized SDK or registered add-on model record, it recursively copies its collection graph into immutable collections. Raw JSON trees and `UnknownEventContent` are separately exposed as recursively immutable ordered maps/lists that preserve nulls. Do not make provider-specific wrapper mutability the public contract.
5. **Document the public Gson constructor.** Add an explicit documented no-argument constructor for service loading. Validate Javadocs with clean Maven module/CI checks, outside the codec TCK.

## Risks / Trade-offs

- [Shared mapper adoption can expose latent provider differences] → Compare provider outputs against the model corpus and add focused parity tests before removing local conversions.
- [Gson and JSON-B returned `null` for a standalone `""` read as `RoomAlias`; callers relying on this are affected] → Reject it in all providers, and keep reading an empty `alias` record field as absent.
- [Jackson no longer auto-detects UTF-16 or UTF-32 byte input] → Decode byte input as UTF-8 in all providers.
- [Tight validation may reject previously accepted malformed payloads] → Treat this as a deliberate correctness fix and use the shared codec exception contract.
- [Deep immutability can require copying large nested event contents] → Apply it at the model/raw-content boundary, preserve lazy event conversion, and benchmark representative large `/sync` fixtures.
- [Standard immutable collection factories may reject null values or lose insertion order] → Use null-preserving immutable wrappers/copies that retain `LinkedHashMap` iteration order.

## Migration Plan

This is a provider-conformance correction. No model wire shape should change except where the existing provider output is demonstrably incorrect. Implement Gson and JSON-B changes with TCK updates, then run each provider's tests and clean Javadoc generation. Record the collection mutability decision in specs/TCK before final implementation.
