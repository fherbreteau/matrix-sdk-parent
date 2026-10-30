package io.github.fherbreteau.matrix_client.model.room.membership;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Request body of inviting a Matrix user to a room. Inviting a third-party identifier uses {@link Invite3pid} on the
 * same endpoint.
 *
 * @param reason the reason set on the resulting {@code m.room.member} event; {@code null} for none
 * @param userId the user to invite; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidinvite POST
 *       /_matrix/client/v3/rooms/{roomId}/invite
 */
public record InviteUserRequest(String reason, UserId userId) {

    /**
     * Creates an invite request.
     *
     * @param reason the reason set on the membership event
     * @param userId the user to invite
     * @throws NullPointerException if {@code userId} is {@code null}
     */
    public InviteUserRequest {
        requireNonNull(userId);
    }
}
