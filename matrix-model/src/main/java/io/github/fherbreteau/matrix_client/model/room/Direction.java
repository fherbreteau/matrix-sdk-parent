package io.github.fherbreteau.matrix_client.model.room;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Direction in which room events are paginated.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidmessages GET
 *       /_matrix/client/v3/rooms/{roomId}/messages
 */
public enum Direction implements ProtocolEnumValue {
    /** Paginate forwards in chronological order ({@code f}). */
    FORWARD("f"),
    /** Paginate backwards in reverse chronological order ({@code b}). */
    BACKWARD("b");

    private final String wireValue;

    Direction(String wireValue) {
        this.wireValue = wireValue;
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
        return wireValue;
    }

    /**
     * Returns the exact protocol token.
     *
     * @return the protocol token
     */
    @Override
    public String wireValue() {
        return wireValue;
    }

}
