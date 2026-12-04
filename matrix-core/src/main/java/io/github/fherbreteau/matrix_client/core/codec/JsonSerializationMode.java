package io.github.fherbreteau.matrix_client.core.codec;

/** Selects the validation rules used when serializing JSON. */
public enum JsonSerializationMode {
    /** Compact canonical form; finite fractional values are allowed. */
    REQUEST,
    /** Canonical JSON value restrictions for event contents and signed objects. */
    CANONICAL_JSON
}
