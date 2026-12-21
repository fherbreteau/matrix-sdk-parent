package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Response body of the list of users whose device identity keys changed between two sync tokens.
 *
 * @param changed the users who added new device identity keys or removed a device with identity keys; {@code null} when
 *                    absent
 * @param left    the users who may have left all the end-to-end encrypted rooms they shared with the current user;
 *                    {@code null} when absent
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3keyschanges GET
 *       /_matrix/client/v3/keys/changes
 */
public record KeysChangesResponse(List<UserId> changed, List<UserId> left) {
    /** Creates a KeysChangesResponse value. */
    public KeysChangesResponse {
        changed = ModelValues.immutableValue(changed);
        left = ModelValues.immutableValue(left);
    }

}
