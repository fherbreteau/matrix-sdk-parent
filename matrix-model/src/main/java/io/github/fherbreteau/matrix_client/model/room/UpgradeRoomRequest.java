package io.github.fherbreteau.matrix_client.model.room;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Request body of the upgrade of a room to a new room version.
 *
 * @param additionalCreators the users to consider as room creators in addition to the sender, when the new room version
 *                               supports additional creators; {@code null} for none. Added in Matrix v1.16.
 * @param newVersion         the room version of the replacement room; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidupgrade POST
 *       /_matrix/client/v3/rooms/{roomId}/upgrade
 * @matrix.changed v1.16 Added {@code additional_creators}.
 */
public record UpgradeRoomRequest(List<UserId> additionalCreators, String newVersion) {

    /**
     * Creates a room upgrade request.
     *
     * @param additionalCreators the additional room creators
     * @param newVersion         the room version of the replacement room
     * @throws NullPointerException if {@code newVersion} is {@code null}
     */
    public UpgradeRoomRequest {
        additionalCreators = ModelValues.immutableValue(additionalCreators);

        requireNonNull(newVersion);
    }
}
