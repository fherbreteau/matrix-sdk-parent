package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Purpose of a cross-signing key.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#cross-signing Cross-signing
 */
public enum CrossSigningKeyUsage implements ProtocolEnumValue {
    /** Master key of the user, which signs the other cross-signing keys ({@code master}). */
    MASTER("master"),
    /** Self-signing key, which signs the devices of the user ({@code self_signing}). */
    SELF_SIGNING("self_signing"),
    /** User-signing key, which signs the master keys of other users ({@code user_signing}). */
    USER_SIGNING("user_signing");

    private final String wireValue;

    CrossSigningKeyUsage(String wireValue) {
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
