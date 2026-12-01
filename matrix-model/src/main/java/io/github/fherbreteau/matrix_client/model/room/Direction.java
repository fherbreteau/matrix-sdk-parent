package io.github.fherbreteau.matrix_client.model.room;

/**
 * Direction in which room events are paginated.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidmessages GET
 *       /_matrix/client/v3/rooms/{roomId}/messages
 */
public enum Direction {
    /** Paginate forwards in chronological order ({@code f}). */
    FORWARD("f"),
    /** Paginate backwards in reverse chronological order ({@code b}). */
    BACKWARD("b");

    private final String value;

    Direction(String value) {
        this.value = value;
    }

    /**
     * Returns the Matrix protocol value for this pagination direction.
     *
     * @return {@code f} for {@link #FORWARD}, or {@code b} for {@link #BACKWARD}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidmessages GET
     *       /_matrix/client/v3/rooms/{roomId}/messages
     */
    @Override
    public String toString() {
        return value;
    }
}
