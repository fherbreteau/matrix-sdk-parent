package io.github.fherbreteau.matrix_client.model.room;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Visibility of a room in the published room directory of the homeserver.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom POST
 *       /_matrix/client/v3/createRoom
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3directorylistroomroomid GET
 *       /_matrix/client/v3/directory/list/room/{roomId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3directorylistroomroomid PUT
 *       /_matrix/client/v3/directory/list/room/{roomId}
 */
public enum Visibility implements ProtocolEnumValue {
    /** The room is listed in the published room directory ({@code public}). */
    PUBLIC("public"),
    /** The room is not listed in the published room directory ({@code private}). */
    PRIVATE("private");

    private final String wireValue;

    Visibility(String wireValue) {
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
