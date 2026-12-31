package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.MessageSearchManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.relations.RelationsResponse;
import io.github.fherbreteau.matrix_client.model.relations.ThreadsResponse;
import io.github.fherbreteau.matrix_client.model.search.SearchRequest;
import io.github.fherbreteau.matrix_client.model.search.SearchResponse;

public class MessageSearchManagementImpl implements MessageSearchManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public MessageSearchManagementImpl(URI baseUri, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public SearchResponse search(SearchRequest request, String nextBatch) {
        return searchCall(request, nextBatch).execute(transport);
    }

    ApiCall<SearchResponse> searchCall(SearchRequest request, String nextBatch) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/search");
        if (nextBatch != null) {
            builder.queryParam("next_batch", nextBatch);
        }
        String body = codec.serialize(Objects.requireNonNull(request));
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.post(builder.build(), authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), SearchResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public RelationsResponse getRelations(RoomId roomId, EventId eventId, String relType, String eventType, String from,
            String to, Integer limit) {
        return getRelationsCall(roomId, eventId, relType, eventType, from, to, limit).execute(transport);
    }

    ApiCall<RelationsResponse> getRelationsCall(RoomId roomId, EventId eventId, String relType, String eventType,
            String from, String to, Integer limit) {
        Objects.requireNonNull(roomId);
        Objects.requireNonNull(eventId);
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/rooms/{roomId}/relations/{eventId}",
                roomId, eventId);
        if (relType != null) {
            builder.path("/{relType}", relType);
            if (eventType != null) {
                builder.path("/{eventType}", eventType);
            }
        } else if (eventType != null) {
            throw new IllegalArgumentException("eventType requires relType");
        }
        if (from != null) {
            builder.queryParam("from", from);
        }
        if (to != null) {
            builder.queryParam("to", to);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(builder.build(), authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), RelationsResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public ThreadsResponse getThreads(RoomId roomId, String from, Integer limit) {
        return getThreadsCall(roomId, from, limit).execute(transport);
    }

    ApiCall<ThreadsResponse> getThreadsCall(RoomId roomId, String from, Integer limit) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/rooms/{roomId}/threads",
                Objects.requireNonNull(roomId));
        if (from != null) {
            builder.queryParam("from", from);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(builder.build(), authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), ThreadsResponse.class);
            }
            throw handler.handleException(response);
        });
    }
}
