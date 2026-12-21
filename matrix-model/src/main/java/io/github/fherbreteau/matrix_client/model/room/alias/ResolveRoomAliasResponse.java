package io.github.fherbreteau.matrix_client.model.room.alias;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.RoomId;

/**
 * Room ID that a room alias resolves to, with the servers that know about the alias.
 *
 * @param roomId  the room the alias points to; {@code null} if the server omitted it, which the specification allows
 * @param servers the names of the servers aware of this alias, which can be used as {@code via} servers to join the
 *                    room; {@code null} if the server omitted them
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3directoryroomroomalias GET
 *       /_matrix/client/v3/directory/room/{roomAlias}
 */
public record ResolveRoomAliasResponse(RoomId roomId, List<String> servers) {
    /** Creates a ResolveRoomAliasResponse value. */
    public ResolveRoomAliasResponse {
        servers = ModelValues.immutableValue(servers);
    }

}
