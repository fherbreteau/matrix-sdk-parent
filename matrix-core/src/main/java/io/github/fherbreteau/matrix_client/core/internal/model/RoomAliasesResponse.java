package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.RoomAlias;

/**
 * Response body of the list of the local aliases of a room.
 *
 * @param aliases the local aliases of the room
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidaliases GET
 *       /_matrix/client/v3/rooms/{roomId}/aliases
 */
public record RoomAliasesResponse(List<RoomAlias> aliases) {
}
