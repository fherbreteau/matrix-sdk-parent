package io.github.fherbreteau.matrix_client.model.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Objects;

/**
 * Public key of a one-time or fallback key, sent as a plain string.
 * <p>
 * A key that carries signatures is a {@link SignedKey}, sent as a JSON object instead. A one-time key is used once; a
 * fallback key has the same format but can be used several times, when the one-time keys of the device are exhausted.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-algorithms Key algorithms
 * @spec https://spec.matrix.org/v1.19/client-server-api/#one-time-and-fallback-keys One-time and fallback keys
 */
public class Key {

    private final String value;

    /**
     * Creates a key.
     *
     * @param value the public key, encoded in unpadded base64
     * @throws NullPointerException if {@code value} is {@code null}
     */
    public Key(String value) {
        this.value = requireNonNull(value);
    }

    /**
     * Returns the public key.
     *
     * @return the public key, encoded in unpadded base64
     */
    public String value() {
        return value;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Keys are equal when they have the same runtime class and public key value.
     *
     * @param other {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean equals(Object other) {
        return other != null && other.getClass() == getClass() && value.equals(((Key) other).value);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int hashCode() {
        return Objects.hash(getClass(), value);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return "Key[value=" + value + "]";
    }
}
