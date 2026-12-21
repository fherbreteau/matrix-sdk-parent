package io.github.fherbreteau.matrix_client.model.room.membership;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Members currently joined to a room, with their profile in the room.
 *
 * @param joined the joined members, keyed by user ID; {@code null} if the server omitted it
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidjoined_members GET
 *       /_matrix/client/v3/rooms/{roomId}/joined_members
 */
public record JoinedMembersResponse(Map<UserId, RoomMember> joined) {
    /** Creates a JoinedMembersResponse value. */
    public JoinedMembersResponse {
        joined = ModelValues.immutableValue(joined);
    }

}
