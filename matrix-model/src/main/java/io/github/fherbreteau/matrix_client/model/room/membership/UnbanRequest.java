package io.github.fherbreteau.matrix_client.model.room.membership;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Request body of unbanning a user from a room.
 *
 * @param reason the reason set on the updated {@code m.room.member} event of the unbanned user; {@code null} for none
 * @param userId the user to unban; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidunban POST
 *       /_matrix/client/v3/rooms/{roomId}/unban
 */
public record UnbanRequest(String reason, UserId userId) {

    /**
     * Creates an unban request.
     *
     * @param reason the reason set on the membership event
     * @param userId the user to unban
     * @throws NullPointerException if {@code userId} is {@code null}
     */
    public UnbanRequest {
        requireNonNull(userId);
    }
}
