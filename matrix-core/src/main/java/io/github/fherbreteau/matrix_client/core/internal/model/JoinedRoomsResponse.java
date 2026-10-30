package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.RoomId;

/**
 * Response body of the list of the rooms the user has joined.
 *
 * @param joinedRooms the IDs of the joined rooms
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3joined_rooms GET
 *       /_matrix/client/v3/joined_rooms
 */
public record JoinedRoomsResponse(List<RoomId> joinedRooms) {
}
