package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Algorithm of a public key used for end-to-end encryption, or of the signature made with it.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-algorithms Key algorithms
 */
public enum KeyAlgorithm implements ProtocolEnumValue {
    /** Ed25519 signing key ({@code ed25519}). */
    ED25519("ed25519"),
    /** Unsigned Curve25519 key ({@code curve25519}). */
    CURVE25519("curve25519"),
    /** Curve25519 key sent with its signatures ({@code signed_curve25519}). */
    SIGNED_CURVE25519("signed_curve25519");

    private final String wireValue;

    KeyAlgorithm(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * Returns the exact protocol token.
     *
     * @return the protocol token
     */
    @Override
    public String wireValue() {
        return wireValue;
    }

}
