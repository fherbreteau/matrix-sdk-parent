package io.github.fherbreteau.matrix_client.model.room;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Preset applied by the homeserver when creating a room, which sets the join rules, the history visibility and the
 * guest access of the new room.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom POST
 *       /_matrix/client/v3/createRoom
 */
public enum Preset implements ProtocolEnumValue {
    /** Invite-only room, shared history, guests can join ({@code private_chat}). */
    PRIVATE_CHAT("private_chat"),
    /** Public room, shared history, guests forbidden ({@code public_chat}). */
    PUBLIC_CHAT("public_chat"),
    /**
     * Same settings as {@link #PRIVATE_CHAT}, and all invitees get the same power level as the room creator
     * ({@code trusted_private_chat}).
     *
     * @matrix.changed v1.16 The server should also add the invitees to {@code additional_creators} of the
     *                 {@code m.room.create} event.
     */
    TRUSTED_PRIVATE_CHAT("trusted_private_chat");

    private final String wireValue;

    Preset(String wireValue) {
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

}
