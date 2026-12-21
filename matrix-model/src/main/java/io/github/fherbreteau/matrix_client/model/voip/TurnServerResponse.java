package io.github.fherbreteau.matrix_client.model.voip;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.time.Duration;
import java.util.List;

/**
 * Credentials of the TURN servers that the client uses when initiating calls.
 *
 * @param username the username to authenticate with
 * @param password the password to authenticate with
 * @param uris     the TURN server URIs, with the {@code turn:} or {@code turns:} scheme
 * @param ttl      how long the credentials remain valid
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3voipturnserver GET
 *       /_matrix/client/v3/voip/turnServer
 */
public record TurnServerResponse(String username, String password, List<URI> uris, Duration ttl) {

    /**
     * Creates TURN server credentials.
     *
     * @param username the username to authenticate with
     * @param password the password to authenticate with
     * @param uris     the TURN server URIs
     * @param ttl      how long the credentials remain valid
     * @throws NullPointerException if any argument is {@code null}
     */
    public TurnServerResponse {
        uris = ModelValues.immutableValue(uris);

        requireNonNull(username);
        requireNonNull(password);
        requireNonNull(uris);
        requireNonNull(ttl);
    }
}
