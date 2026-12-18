# Proposal

## Why

The Jackson 2 review found multiple paths where JSON values can be silently misrepresented: strict Canonical JSON rules are not selected per payload, parameterized decoding falls through inconsistent paths, enum wire values depend on `toString()`, and numeric/record/model mapping assumptions can corrupt or reject valid data. Large response decoding also retains avoidable duplicate object graphs.

## What Changes

- Apply strict Canonical JSON rules only to explicitly strict payloads, preserving ordinary request-body numeric behavior.
- Make parameterized decoding support complete and consistent for supported `Type` shapes, rejecting unsupported forms explicitly without raw-type fallbacks.
- Use stable explicit enum wire values independent of presentation methods.
- Correct extra-property handling, numeric exactness/range checks, scalar-record identification, wire-name mappings, and timestamp conversion scope.
- Reduce peak memory for ordinary typed decoding while retaining the required raw event-content behavior; validate with large-response benchmarks or fixtures.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `json-codecs`: Define consistent strict serialization, parameterized decoding, wire mapping, numeric conversion, and codec memory behavior.
- `sdk-api-and-models`: Define stable wire-value semantics for closed enums and explicit compatibility expectations for public record evolution.
- `testing-and-conformance`: Expand shared codec conformance to exercise cross-codec enum and model wire contracts where shared behavior is intended.

## Impact

Expected areas include Jackson 2 implementation and tests, shared `matrix-core` serialization/type-mapping facilities, model enum conventions and compatibility guidance, and the codec TCK. Any changes to model wire metadata or serialization SPI must preserve serialization-library independence and be evaluated for source, binary, and wire compatibility.
