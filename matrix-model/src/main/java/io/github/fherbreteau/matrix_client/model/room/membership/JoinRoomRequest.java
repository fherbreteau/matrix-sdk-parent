package io.github.fherbreteau.matrix_client.model.room.membership;

/**
 * Request body of joining a room, by room ID or by room ID or alias.
 *
 * @param reason           the reason set on the resulting {@code m.room.member} event; {@code null} for none
 * @param thirdPartySigned the signed proof that the user owns the third-party identifier invited to the room, when
 *                             accepting a third-party invite; {@code null} otherwise
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidjoin POST
 *       /_matrix/client/v3/rooms/{roomId}/join
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
 *       /_matrix/client/v3/join/{roomIdOrAlias}
 */
public record JoinRoomRequest(String reason, ThirdPartySigned thirdPartySigned) {
}
