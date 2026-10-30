package io.github.fherbreteau.matrix_client.model.presence;

/**
 * Presence state of a user, as carried by {@code m.presence} events and used by the {@code set_presence} parameter of
 * {@code /sync}.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mpresence m.presence
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync GET /_matrix/client/v3/sync
 */
public enum Presence {
    /** The user is not connected ({@code offline}). */
    OFFLINE,
    /** The user is connected and active ({@code online}). */
    ONLINE,
    /** The user is connected but idle or away ({@code unavailable}). */
    UNAVAILABLE
}
