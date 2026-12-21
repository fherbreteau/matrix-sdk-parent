package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Response body of the claim of one-time keys. A claimed key is a one-time key when one is available, and otherwise a
 * fallback key.
 * <p>
 * A user or device that the homeserver could reach but does not know is missing from {@code oneTimeKeys}; no failure is
 * recorded for it.
 *
 * @param failures    the remote homeservers that could not be reached, mapped from server name to an error object;
 *                        {@code null} or empty when every server answered
 * @param oneTimeKeys the claimed keys, mapped from user ID to a map from device ID to a map from
 *                        {@code <algorithm>:<key_id>} to the key; a {@link SignedKey} for signed algorithms, a plain
 *                        {@link Key} otherwise
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysclaim POST
 *       /_matrix/client/v3/keys/claim
 */
public record KeysClaimResponse(Map<String, Map<String, Object>> failures,
        Map<UserId, Map<DeviceId, Map<KeyId, Key>>> oneTimeKeys) {

    /**
     * Creates a key claim response.
     *
     * @param failures    the unreachable remote homeservers, or {@code null}
     * @param oneTimeKeys the claimed keys
     * @throws NullPointerException if {@code oneTimeKeys} is {@code null}
     */
    public KeysClaimResponse {
        failures = ModelValues.immutableValue(failures);
        oneTimeKeys = ModelValues.immutableValue(oneTimeKeys);

        requireNonNull(oneTimeKeys);
    }
}
