package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.VoipManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.voip.TurnServerResponse;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link VoipManagement}. Every operation returns without waiting for the network and gives the
 * result of the blocking form. The exceptions documented as thrown complete the returned future instead, and cancelling
 * a future cancels the request in flight.
 */
public interface AsyncVoipManagement {

    /**
     * Retrieves TURN server credentials and expiry information for the authenticated user.
     *
     * @return a future completed with TURN server URIs, credentials, and validity period
     * @throws MatrixException if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3voipturnserver GET
     *       /_matrix/client/v3/voip/turnServer
     */
    CompletableFuture<TurnServerResponse> getTurnServer();
}
