package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

/**
 * Request body of the publication of the end-to-end encryption keys of the current device.
 *
 * @param deviceKeys   the identity keys of the device; {@code null} when no new identity keys are required
 * @param oneTimeKeys  the one-time public keys for "pre-key" messages, keyed by {@code <algorithm>:<key_id>}; a
 *                         {@link SignedKey} for signed algorithms such as {@code signed_curve25519}, a plain
 *                         {@link Key} otherwise. {@code null} when no new one-time keys are required.
 * @param fallbackKeys the fallback keys used when the one-time keys of the device are exhausted, at most one per
 *                         algorithm, keyed by {@code <algorithm>:<key_id>}, in the same format as {@code oneTimeKeys},
 *                         with {@link SignedKey#fallback()} set to {@code true} for a signed key; {@code null} when no
 *                         new fallback key is required
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysupload POST
 *       /_matrix/client/v3/keys/upload
 * @spec https://spec.matrix.org/v1.19/client-server-api/#one-time-and-fallback-keys One-time and fallback keys
 */
public record KeysUploadRequest(DeviceKeys deviceKeys, Map<KeyId, Key> oneTimeKeys, Map<KeyId, Key> fallbackKeys) {
    /** Creates a KeysUploadRequest value. */
    public KeysUploadRequest {
        oneTimeKeys = ModelValues.immutableValue(oneTimeKeys);
        fallbackKeys = ModelValues.immutableValue(fallbackKeys);
    }

}
