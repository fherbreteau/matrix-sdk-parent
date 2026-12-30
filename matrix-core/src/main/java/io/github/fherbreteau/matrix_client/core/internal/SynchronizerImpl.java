package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.Synchronizer;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.FilterIdBody;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.filter.Filter;
import io.github.fherbreteau.matrix_client.model.presence.Presence;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;

/**
 * SynchronizerImpl
 */
public class SynchronizerImpl implements Synchronizer {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public SynchronizerImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public SyncResponse syncImmediate(String filter, Boolean fullState, Presence presence, String since,
            Boolean useStateAfter) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/sync");
        queryParams(builder, filter, fullState, presence, since, useStateAfter);
        builder.queryParam("timeout", 0);
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        Response response = transport.get(builder.build(), authHeaders);
        return processResponse(response);
    }

    @Override
    public CompletableFuture<SyncResponse> sync(String filter, Boolean fullState, Presence presence, String since,
            int timeout, Boolean useStateAfter) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/sync");
        queryParams(builder, filter, fullState, presence, since, useStateAfter);
        builder.queryParam("timeout", timeout);
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        CompletableFuture<Response> response = transport.getAsync(builder.build(), authHeaders);
        return Futures.apply(response, this::processResponse);
    }

    private SyncResponse processResponse(Response response) {
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), SyncResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public String registerFilter(Filter filter) {
        URI filterUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/user/{userId}/filter", authentication.userId()).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(filter);
        Response response = transport.post(filterUri, authHeaders, body);
        if (response.isSuccess()) {
            FilterIdBody filterId = codec.deserialize(response.body(), FilterIdBody.class);
            return filterId.filterId();
        }
        throw handler.handleException(response);
    }

    @Override
    public Filter getFilter(String filderId) {
        URI filterUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/user/{userId}/filter/{filterId}", authentication.userId(), filderId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        Response response = transport.get(filterUri, authHeaders);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), Filter.class);
        }
        throw handler.handleException(response);
    }

    private void queryParams(UriBuilder builder, String filter, Boolean fullState, Presence presence, String since,
            Boolean useStateAfter) {
        if (filter != null) {
            builder.queryParam("filter", filter);
        }
        if (fullState != null) {
            builder.queryParam("full_state", fullState);
        }
        if (presence != null) {
            builder.queryParam("presence", presence);
        }
        if (since != null) {
            builder.queryParam("since", since);
        }
        if (useStateAfter != null) {
            builder.queryParam("use_state_after", useStateAfter);
        }

    }
}
