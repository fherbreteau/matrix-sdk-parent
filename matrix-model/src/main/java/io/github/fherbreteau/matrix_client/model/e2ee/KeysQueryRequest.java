package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Request body of the download of the device identity keys of a set of users.
 *
 * @param deviceKeys the keys to download, mapped from user ID to the list of device IDs to query; an empty list
 *                       requests every device of the user
 * @param timeout    how long to wait when downloading keys from remote servers, sent in milliseconds; {@code null} for
 *                       the server default. Ten seconds is the recommended value.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysquery POST
 *       /_matrix/client/v3/keys/query
 */
public record KeysQueryRequest(Map<UserId, List<DeviceId>> deviceKeys, Duration timeout) {

    /**
     * Creates a key query request.
     *
     * @param deviceKeys the keys to download
     * @param timeout    how long to wait for remote servers, or {@code null}
     * @throws NullPointerException if {@code deviceKeys} is {@code null}
     */
    public KeysQueryRequest {
        deviceKeys = ModelValues.immutableValue(deviceKeys);

        requireNonNull(deviceKeys);
    }
}
