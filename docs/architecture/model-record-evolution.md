# Public model record evolution policy

Status: **accepted**
Scope: `matrix-model` public records (request bodies, response bodies, event contents, identifiers)

## Rule

Before a public model record's components change, the change MUST be reviewed against the checklist below and the chosen evolution strategy MUST be documented in the pull request. The compatibility snapshot in `matrix-tck/src/test/resources/record-shapes.properties` fails any unexpected wire-shape change, so a component change without a snapshot update is caught by CI.

## Compatibility review checklist

For every proposed change to a public record, answer all four questions:

1. **Source compatibility**: does existing code that constructs, destructures, or switches on the record still compile? Adding a component breaks every caller of the canonical constructor; changing a component type breaks callers that pass or read that component.
2. **Binary compatibility**: does existing compiled code still link? Adding or removing a component changes the canonical constructor signature (binary incompatible). Changing an accessor return type is binary incompatible.
3. **Equality and hash code**: records derive `equals`/`hashCode` from all components. Adding a component changes equality semantics: two values that were equal before may differ after. This is a behavioral change even when source and binary compatible.
4. **Serialization (wire shape)**: does the JSON wire shape change? The codec maps component names to wire names; renaming, adding, or removing a component changes the serialized form. The `record-shapes.properties` snapshot and `MatrixModelCodecCorpusTest` detect this.

## Extension alternatives

When a new optional protocol field appears, prefer an extension strategy over changing the existing record:

- **Add the field to the existing record** only when the specification adds it to the same object and the record is not yet widely constructed by callers. Document the constructor, accessor, equality, binary, and wire-shape impact.
- **Keep the existing record unchanged and add a new record** (for example a response subtype or a wrapper) when the field is optional and the existing record is part of a stable API. This preserves source and binary compatibility for existing callers.
- **Use `otherProperties`/`other`** for fields the SDK does not model explicitly; they are captured and flattened by the codecs without a record change.

## Enforcement

- `MatrixModelCodecCorpusTest.publicModelRecordShapesMatchCompatibilitySnapshot` fails when a record's components or serialized JSON keys change without updating `record-shapes.properties`.
- `MatrixModelCodecCorpusTest.publicModelRecordsRoundTripThroughJsonCodec` fails when a record no longer round-trips through the codec.
- `JsonCodecContractTest.publicRecordComponentsAndSerializedShapeRequireExplicitReview` pins a representative record (`RequestTokenResponse`) to verify constructor and wire-shape stability.
