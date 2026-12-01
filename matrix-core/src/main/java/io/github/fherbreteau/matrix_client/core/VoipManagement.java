package io.github.fherbreteau.matrix_client.core;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.model.voip.TurnServerResponse;

/**
 * Retrieves TURN server configuration for VoIP calls.
 *
 * <p>
 * The operation requires an access token. Homeserver and transport failures are reported as {@link MatrixException};
 * rate-limited responses use {@link RateLimitMatrixException}.
 */
public interface VoipManagement {

    /**
     * Retrieves TURN server credentials and expiry information for the authenticated user.
     *
     * @return TURN server URIs, credentials, and validity period
     * @throws MatrixException if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3voipturnserver GET
     *       /_matrix/client/v3/voip/turnServer
     */
    TurnServerResponse getTurnServer();
}
