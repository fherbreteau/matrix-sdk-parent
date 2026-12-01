package io.github.fherbreteau.matrix_client.model.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Public key sent with its signatures, as a JSON object with a {@code key} and a {@code signatures} field, for example
 * a {@code signed_curve25519} one-time or fallback key.
 * <p>
 * The {@code fallback} field is part of the signed object: it must be set before signing, and kept as received to
 * verify the signatures.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-algorithms Key algorithms
 * @spec https://spec.matrix.org/v1.19/appendices/#signing-json Signing JSON
 */
public class SignedKey extends Key {

    private final Map<UserId, Map<KeyId, String>> signatures;

    private final Boolean fallback;

    /**
     * Creates a signed key that does not say whether it is a fallback key.
     *
     * @param value      the public key, encoded in unpadded base64
     * @param signatures the signatures of the key object, mapped from the signing user to a map from the signing key to
     *                       the signature, encoded in unpadded base64
     * @throws NullPointerException if {@code value} or {@code signatures} is {@code null}
     */
    public SignedKey(String value, Map<UserId, Map<KeyId, String>> signatures) {
        this(value, signatures, null);
    }

    /**
     * Creates a signed key.
     *
     * @param value      the public key, encoded in unpadded base64
     * @param signatures the signatures of the key object, mapped from the signing user to a map from the signing key to
     *                       the signature, encoded in unpadded base64
     * @param fallback   {@code true} for a fallback key, as the specification asks when uploading a signed fallback
     *                       key; {@code null} when absent
     * @throws NullPointerException if {@code value} or {@code signatures} is {@code null}
     */
    public SignedKey(String value, Map<UserId, Map<KeyId, String>> signatures, Boolean fallback) {
        super(value);
        this.signatures = requireNonNull(signatures);
        this.fallback = fallback;
    }

    /**
     * Returns the signatures of the key object.
     *
     * @return the signatures, mapped from the signing user to a map from the signing key to the signature
     */
    public Map<UserId, Map<KeyId, String>> signatures() {
        return signatures;
    }

    /**
     * Returns whether this key is a fallback key.
     *
     * @return {@code true} for a fallback key; {@code null} when the field is absent
     */
    public Boolean fallback() {
        return fallback;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Signed keys are equal when their public key values, signatures, and fallback fields are equal.
     *
     * @param other {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean equals(Object other) {
        return super.equals(other) && signatures.equals(((SignedKey) other).signatures)
                && Objects.equals(fallback, ((SignedKey) other).fallback);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), signatures, fallback);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return "SignedKey[value=" + value() + ", signatures=" + signatures + ", fallback=" + fallback + "]";
    }
}
