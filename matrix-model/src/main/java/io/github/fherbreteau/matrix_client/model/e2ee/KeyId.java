package io.github.fherbreteau.matrix_client.model.e2ee;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.DeviceId;

/**
 * Identifier of a key, written {@code <algorithm>:<key_identifier>} in JSON. It names the key that made a signature and
 * the keys of the key maps.
 * <p>
 * The key identifier depends on the key: the device ID for the identity keys of a device (for example
 * {@code ed25519:JLAFKJWSCS}), the public key itself for cross-signing keys, and an identifier chosen by the client for
 * one-time and fallback keys (for example {@code signed_curve25519:AAAAHQ}).
 *
 * @param algorithm     the algorithm of the key
 * @param keyIdentifier the identifier of the key within its algorithm
 * @spec https://spec.matrix.org/v1.19/appendices/#signing-json Signing JSON
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-algorithms Key algorithms
 */
public record KeyId(KeyAlgorithm algorithm, String keyIdentifier) {

    /**
     * Creates a key identifier.
     *
     * @param algorithm     the algorithm of the key
     * @param keyIdentifier the identifier of the key within its algorithm
     * @throws NullPointerException if {@code algorithm} or {@code keyIdentifier} is {@code null}
     */
    public KeyId {
        requireNonNull(algorithm);
        requireNonNull(keyIdentifier);
    }

    /**
     * Creates the identifier of a key of a device, whose key identifier is the device ID.
     *
     * @param algorithm the algorithm of the key
     * @param deviceId  the device that owns the key
     * @return the key identifier, for example {@code ed25519:JLAFKJWSCS}
     * @throws NullPointerException if {@code algorithm} or {@code deviceId} is {@code null}
     */
    public static KeyId of(KeyAlgorithm algorithm, DeviceId deviceId) {
        return new KeyId(algorithm, deviceId.value());
    }

    /**
     * Parses a key identifier from its JSON form.
     *
     * @param value the key identifier, for example {@code ed25519:JLAFKJWSCS}
     * @return the key identifier
     * @throws NullPointerException     if {@code value} is {@code null}
     * @throws IllegalArgumentException if {@code value} has no colon, or its algorithm is not the exact
     *                                      {@linkplain KeyAlgorithm#wireValue() token} of a {@link KeyAlgorithm}
     */
    public static KeyId of(String value) {
        int colon = value.indexOf(':');
        if (colon < 0) {
            throw new IllegalArgumentException("key identifier must be <algorithm>:<key_identifier>: " + value);
        }
        String token = value.substring(0, colon);
        for (KeyAlgorithm algorithm : KeyAlgorithm.values()) {
            if (algorithm.wireValue().equals(token)) {
                return new KeyId(algorithm, value.substring(colon + 1));
            }
        }
        throw new IllegalArgumentException("unknown key algorithm: " + value);
    }

    /**
     * Returns the key identifier in its JSON form.
     *
     * @return {@code <algorithm>:<key_identifier>}, for example {@code ed25519:JLAFKJWSCS}
     */
    @Override
    public String toString() {
        return algorithm.wireValue() + ":" + keyIdentifier;
    }
}
