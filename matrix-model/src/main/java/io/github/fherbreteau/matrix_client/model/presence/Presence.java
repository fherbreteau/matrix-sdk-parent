package io.github.fherbreteau.matrix_client.model.presence;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Presence state of a user, as carried by {@code m.presence} events and used by the {@code set_presence} parameter of
 * {@code /sync}.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mpresence m.presence
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync GET /_matrix/client/v3/sync
 */
public enum Presence implements ProtocolEnumValue {
    /** The user is not connected ({@code offline}). */
    OFFLINE("offline"),
    /** The user is connected and active ({@code online}). */
    ONLINE("online"),
    /** The user is connected but idle or away ({@code unavailable}). */
    UNAVAILABLE("unavailable");

    private final String wireValue;

    Presence(String wireValue) {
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
