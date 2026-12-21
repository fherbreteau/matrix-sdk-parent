package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.time.Duration;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Request body of the claim of one-time keys, used to establish encrypted sessions with other devices.
 *
 * @param oneTimeKeys the keys to claim, mapped from user ID to a map from device ID to the algorithm of the key to
 *                        claim, for example {@link KeyAlgorithm#SIGNED_CURVE25519}
 * @param timeout     how long to wait when downloading keys from remote servers, sent in milliseconds; {@code null} for
 *                        the server default. Ten seconds is the recommended value.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysclaim POST
 *       /_matrix/client/v3/keys/claim
 */
public record KeysClaimRequest(Map<UserId, Map<DeviceId, KeyAlgorithm>> oneTimeKeys, Duration timeout) {

    /**
     * Creates a key claim request.
     *
     * @param oneTimeKeys the keys to claim
     * @param timeout     how long to wait for remote servers, or {@code null}
     * @throws NullPointerException if {@code oneTimeKeys} is {@code null}
     */
    public KeysClaimRequest {
        oneTimeKeys = ModelValues.immutableValue(oneTimeKeys);

        requireNonNull(oneTimeKeys);
    }
}
