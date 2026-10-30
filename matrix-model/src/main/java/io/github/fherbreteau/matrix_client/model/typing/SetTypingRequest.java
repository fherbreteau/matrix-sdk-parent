package io.github.fherbreteau.matrix_client.model.typing;

import java.time.Duration;

/**
 * Request body that tells the homeserver whether the user is typing in a room.
 *
 * @param typing  whether the user is typing
 * @param timeout how long the user is marked as typing; {@code null} is allowed when {@code typing} is {@code false}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidtypinguserid PUT
 *       /_matrix/client/v3/rooms/{roomId}/typing/{userId}
 */
public record SetTypingRequest(boolean typing, Duration timeout) {
}
