package io.github.fherbreteau.matrix_client.model;

/**
 * Membership state of a user in a room, as carried by the {@code membership} field of an {@code m.room.member} state
 * event.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommember m.room.member
 */
public enum Membership implements ProtocolEnumValue {
    /** The user has been invited to the room ({@code invite}). */
    INVITE("invite"),
    /** The user has joined the room ({@code join}). */
    JOIN("join"),
    /** The user has asked to join the room ({@code knock}). */
    KNOCK("knock"),
    /** The user has left the room, was kicked, or had their invite or knock rejected or withdrawn ({@code leave}). */
    LEAVE("leave"),
    /** The user has been banned from the room ({@code ban}). */
    BAN("ban");

    private final String wireValue;

    Membership(String wireValue) {
        this.wireValue = wireValue;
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

    /**
     * {@inheritDoc}
     * <p>
     * Returns the Matrix membership value represented by this constant.
     *
     * @return the lowercase membership value, such as {@code invite} or {@code join}
     */
    @Override
    public String toString() {
        return wireValue;
    }
}
