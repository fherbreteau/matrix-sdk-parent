package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.events.ClientEvent;

/**
 * Response body of the list of the members of a room.
 *
 * @param chunk the {@code m.room.member} events of the room
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidmembers GET
 *       /_matrix/client/v3/rooms/{roomId}/members
 */
public record MembersResponse(List<ClientEvent> chunk) {
}
