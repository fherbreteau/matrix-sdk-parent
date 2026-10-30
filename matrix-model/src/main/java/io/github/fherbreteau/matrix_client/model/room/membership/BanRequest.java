package io.github.fherbreteau.matrix_client.model.room.membership;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Request body of banning a user from a room.
 *
 * @param reason the reason set on the updated {@code m.room.member} event of the banned user; {@code null} for none
 * @param userId the user to ban; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidban POST
 *       /_matrix/client/v3/rooms/{roomId}/ban
 */
public record BanRequest(String reason, UserId userId) {

    /**
     * Creates a ban request.
     *
     * @param reason the reason set on the membership event
     * @param userId the user to ban
     * @throws NullPointerException if {@code userId} is {@code null}
     */
    public BanRequest {
        requireNonNull(userId);
    }
}
