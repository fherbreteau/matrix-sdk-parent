# Design

## Context

See [proposal.md](proposal.md) for motivation. Jackson 2/3 already use `ModelJsonMapper` for common model conventions, while Gson and JSON-B retain provider-local model conversion. The shared codec TCK currently exercises generic decoding but does not cover the review's specific cases. Gson currently uses `List.copyOf`, which rejects null elements; JSON-B only accepts exact `List`/`Map` parameterized raw types and converts non-true JSON values to false for Boolean targets. Some `matrix-model` records already defensively copy collection components; the collection policy should be centralized at model construction/conversion rather than imposed by provider-specific collection wrappers.

## Goals / Non-Goals

**Goals:**
- Align Gson and JSON-B with shared observable model conversion semantics and TCK behavior.
- Reject malformed Boolean/enum inputs instead of silently accepting provider-specific coercions.
- Preserve JSON nulls while delegating collection immutability of recognized models to the model layer; expose raw JSON trees immutably without losing order/nulls.
- Remove the Gson Javadoc warning and confirm all provider Javadocs are warning-free.

**Non-Goals:**
- Change the accepted `TypeRef` API or add a new codec adapter SPI.
- Replace native JSON parsing/tree APIs with another provider library.
- Add serialization annotations or dependencies to `matrix-model` or `matrix-core`.

## Decisions

1. **Require observable parity, not a specific helper dependency.** Gson and JSON-B may reuse `ModelJsonMapper` for identifiers, wire names, extra-property flattening/capture, record field mapping, and shared type conversion. Provider implementations may retain equivalent local code where reuse is impractical; the shared TCK is authoritative. Keep native tree conversion and scalar-specific operations within each provider.
2. **Implement the supported `TypeRef` shapes consistently.** Support the collection/map abstractions and nested/parameterized records expected by the shared contract; fail explicitly for unsupported or malformed types rather than passing through to provider defaults with different semantics.
3. **Validate JSON kinds before conversion.** Boxed `Boolean` accepts JSON null; primitive `boolean` rejects null; both accept only JSON true/false otherwise. Strings/numbers are rejected. Enum values use the exact stable wire token shared by all providers, without a JSON-B-only case-insensitive fallback.
4. **Keep parser containers temporary and let model construction own immutability.** Gson/JSON-B parsing must preserve JSON nulls and insertion order in mutable temporary lists/maps. When conversion targets a recognized SDK or registered add-on model record, the model/conversion boundary recursively copies its collection graph into immutable collections. Raw JSON trees and `UnknownEventContent` are separately exposed as recursively immutable ordered maps/lists that preserve nulls. Do not make provider-specific wrapper mutability the public contract.
5. **Document the public Gson constructor.** Add an explicit documented no-argument constructor for service loading. Validate Javadocs with clean Maven module/CI checks, outside the codec TCK.

## Risks / Trade-offs

- [Shared mapper adoption can expose latent provider differences] → Compare provider outputs against the model corpus and add focused parity tests before removing local conversions.
- [Tight validation may reject previously accepted malformed payloads] → Treat this as a deliberate correctness fix and use the shared codec exception contract.
- [Deep immutability can require copying large nested event contents] → Apply it at the model/raw-content boundary, preserve lazy event conversion, and benchmark representative large `/sync` fixtures.
- [Standard immutable collection factories may reject null values or lose insertion order] → Use null-preserving immutable wrappers/copies that retain `LinkedHashMap` iteration order.

## Migration Plan

This is a provider-conformance correction. No model wire shape should change except where the existing provider output is demonstrably incorrect. Implement Gson and JSON-B changes with TCK updates, then run each provider's tests and clean Javadoc generation. Record the collection mutability decision in specs/TCK before final implementation.
