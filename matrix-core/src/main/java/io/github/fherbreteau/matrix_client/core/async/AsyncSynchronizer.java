package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.Synchronizer;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.filter.Filter;
import io.github.fherbreteau.matrix_client.model.presence.Presence;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link Synchronizer}. Every operation returns without waiting for the network and gives the
 * result of the blocking form. The exceptions documented as thrown complete the returned future instead, and cancelling
 * a future cancels the request in flight.
 */
public interface AsyncSynchronizer {

    /**
     * Performs a sync request without waiting for a server-side long-poll timeout.
     *
     * @param filter        optional server-side filter identifier
     * @param fullState     whether to return the full room state, or {@code null} to leave the choice to the server
     * @param presence      optional presence value to send
     * @param since         optional sync batch token to continue from
     * @param useStateAfter whether room state is computed after the timeline, or {@code null} if unspecified. Added in
     *                          Matrix v1.16.
     * @return a future completed with the sync response and next batch token
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync GET /_matrix/client/v3/sync
     */
    CompletableFuture<SyncResponse> syncImmediate(String filter, Boolean fullState, Presence presence, String since,
            Boolean useStateAfter);

    /**
     * Starts a sync request and completes its future with the response.
     *
     * @param filter        optional server-side filter identifier
     * @param fullState     whether to return the full room state, or {@code null} to leave the choice to the server
     * @param presence      optional presence value to send
     * @param since         optional sync batch token to continue from
     * @param timeout       maximum long-poll duration in milliseconds
     * @param useStateAfter whether room state is computed after the timeline, or {@code null} if unspecified. Added in
     *                          Matrix v1.16.
     * @return a future completed with the sync response
     * @throws MatrixException if the request cannot be started
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync GET /_matrix/client/v3/sync
     */
    CompletableFuture<SyncResponse> sync(String filter, Boolean fullState, Presence presence, String since, int timeout,
            Boolean useStateAfter);

    /**
     * Stores a filter on the homeserver for subsequent sync requests.
     *
     * @param filter filter definition to store
     * @return a future completed with the server-assigned filter identifier
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code filter} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridfilter POST
     *       /_matrix/client/v3/user/{userId}/filter
     */
    CompletableFuture<String> registerFilter(Filter filter);

    /**
     * Retrieves a filter previously stored on the homeserver.
     *
     * @param filderId server-assigned filter identifier
     * @return a future completed with the filter definition
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3useruseridfilterfilterid GET
     *       /_matrix/client/v3/user/{userId}/filter/{filterId}
     */
    CompletableFuture<Filter> getFilter(String filderId);
}
