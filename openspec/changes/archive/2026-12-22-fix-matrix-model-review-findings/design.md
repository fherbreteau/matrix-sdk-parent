# Design

## Context

See [proposal.md](proposal.md) for motivation. The model layer uses public Java records and closed enums without serialization annotations. Existing codec behavior is provider-specific in places, while TCK infrastructure already exercises multiple JSON codecs. Project constraints require models to remain serialization-technology-independent and closed sets to represent only values defined by the specification.

## Goals / Non-Goals

**Goals:**
- Define an explicit, stable wire token for each closed enum and consistent unknown-token behavior.
- Require recursively immutable, defensively copied collections in recognized model records, including registered add-on event content, and immutable raw/unknown trees.
- Set a compatibility policy for changes to public record components before the API is frozen.
- Make cross-provider and model tests expose drift in collection, enum, and record behavior.

**Non-Goals:**
- Add a JSON library dependency or annotation to `matrix-model`.
- Add arbitrary unknown values to closed enums, which would contradict the project's closed-set policy.
- Change every public record shape in this planning change.

## Decisions

1. **Place collection immutability at the model/raw-content boundary.** Recognized SDK model records recursively copy lists, sets, and maps into immutable collections at construction or conversion boundaries. Registered add-on models are recursively frozen when the SDK converts or exposes them, but the SDK does not control instances constructed directly by add-on authors; documentation SHOULD recommend the same defensive-copy convention without requiring it. Preserve map order and null elements/values; standard `copyOf` methods that reject null are insufficient. Raw JSON trees and `UnknownEventContent` are also recursively frozen at exposure, distinct from typed model construction. JSON providers may use mutable temporary containers while parsing.
2. **Represent enum wire values independently from `toString()`.** Adopt an explicit model-level contract accessible to codecs without bringing serialization technology into the model module. Audit all enums against Matrix v1.19 tokens and test tokens differing from Java names. Unknown values remain errors for closed sets; open-ended protocol values remain strings as already specified by project policy.
2. **Treat record changes as compatibility-sensitive API changes.** Before changing components, answer source, binary, serialized-shape, and extension questions. Prefer existing extension maps or a new response type when growth is anticipated; do not claim records are freely evolvable because wire fields are optional.
3. **Make TCK expectations normative across providers.** Exercise each codec's encoding and decoding of every enum token, unknown enum failure, and representative public record wire shape. Add compatibility snapshots/checks for record evolution proposals.
5. **Coordinate overlapping Jackson work.** This change owns the public model/API compatibility and immutability contract plus cross-provider enum behavior; the Jackson-specific plan owns its implementation defects and numeric/mapping optimizations. Keep delta requirements consistent rather than duplicating conflicting contracts.

## Risks / Trade-offs

- [Recursive defensive copies add allocation cost, particularly for event content] → Keep conversion lazy, benchmark large `/sync` fixtures, and avoid copying more than once at each publication boundary.
- [Immutable wrappers must preserve nulls and map iteration order] → Use null-tolerant wrappers/copies and test nested maps/lists with null values and order-sensitive fixtures.
- [Explicit enum tokens may reveal existing provider-specific wire differences] → Capture current and required values in tests and treat any correction as a serialization compatibility change.
- [A wire-value abstraction can enlarge the public API] → Prefer the smallest additive model-level contract and audit all public enum compatibility implications before adopting it.
- [Record compatibility checks may constrain future model evolution] → Document permitted evolution patterns and use new types/extension properties where additive record components would break consumers.

## Migration Plan

Inventory closed enums and current provider output, then introduce the selected explicit wire contract and update providers/TCK together. Establish record compatibility guidance and tests before changing record components. Do not alter existing public record constructors or serialized shape as part of this plan without separate compatibility review.
