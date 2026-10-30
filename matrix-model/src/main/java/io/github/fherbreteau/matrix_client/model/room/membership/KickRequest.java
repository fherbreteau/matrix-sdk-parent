package io.github.fherbreteau.matrix_client.model.room.membership;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Request body of kicking a user from a room.
 *
 * @param reason the reason set on the updated {@code m.room.member} event of the kicked user; {@code null} for none
 * @param userId the user to kick; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidkick POST
 *       /_matrix/client/v3/rooms/{roomId}/kick
 */
public record KickRequest(String reason, UserId userId) {

    /**
     * Creates a kick request.
     *
     * @param reason the reason set on the membership event
     * @param userId the user to kick
     * @throws NullPointerException if {@code userId} is {@code null}
     */
    public KickRequest {
        requireNonNull(userId);
    }
}
