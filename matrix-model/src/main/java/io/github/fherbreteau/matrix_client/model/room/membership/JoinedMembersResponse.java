package io.github.fherbreteau.matrix_client.model.room.membership;

import java.net.URI;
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

    /**
     * Profile of a joined member in the room.
     *
     * @param avatarUrl   the {@code mxc://} URI of the avatar of the member; {@code null} if none
     * @param displayName the display name of the member; {@code null} if none
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidjoined_members_response-200_roommember
     *       joined_members RoomMember
     */
    public record RoomMember(URI avatarUrl, String displayName) {
    }
}
