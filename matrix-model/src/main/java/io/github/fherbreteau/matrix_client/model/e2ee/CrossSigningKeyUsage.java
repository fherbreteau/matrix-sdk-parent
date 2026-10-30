package io.github.fherbreteau.matrix_client.model.e2ee;

/**
 * Purpose of a cross-signing key.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#cross-signing Cross-signing
 */
public enum CrossSigningKeyUsage {
    /** Master key of the user, which signs the other cross-signing keys ({@code master}). */
    MASTER,
    /** Self-signing key, which signs the devices of the user ({@code self_signing}). */
    SELF_SIGNING,
    /** User-signing key, which signs the master keys of other users ({@code user_signing}). */
    USER_SIGNING
}
