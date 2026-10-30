package io.github.fherbreteau.matrix_client.model.room.membership;

import static java.util.Objects.requireNonNull;

/**
 * Invitation of a user identified by a third-party identifier (email address or phone number), when creating a room or
 * when inviting to an existing room.
 *
 * @param address       the third-party identifier, in the format of {@code medium}
 * @param idAccessToken an access token previously registered with the identity server
 * @param idServer      the host name and port of the identity server used to look up the third-party identifier
 * @param medium        the kind of third-party identifier, for example {@code email}; the specification does not limit
 *                          it to the values it lists
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom_request_invite3pid Invite3pid
 * @spec https://spec.matrix.org/v1.19/appendices/#3pid-types 3PID Types
 */
public record Invite3pid(String address, String idAccessToken, String idServer, String medium) {

    /**
     * Creates a third-party invitation.
     *
     * @param address       the third-party identifier
     * @param idAccessToken an access token registered with the identity server
     * @param idServer      the identity server
     * @param medium        the kind of third-party identifier
     * @throws NullPointerException if any component is {@code null}
     */
    public Invite3pid {
        requireNonNull(address);
        requireNonNull(idAccessToken);
        requireNonNull(idServer);
        requireNonNull(medium);
    }
}
