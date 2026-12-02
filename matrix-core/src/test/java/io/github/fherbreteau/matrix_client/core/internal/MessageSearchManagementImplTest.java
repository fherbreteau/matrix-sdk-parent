package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.relations.RelationsResponse;
import io.github.fherbreteau.matrix_client.model.relations.ThreadsResponse;
import io.github.fherbreteau.matrix_client.model.search.SearchRequest;
import io.github.fherbreteau.matrix_client.model.search.SearchResponse;

class MessageSearchManagementImplTest extends ManagementTestSupport {
    private MessageSearchManagementImpl management() {
        return new MessageSearchManagementImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void searchesAndBuildsAllRelationsAndThreadQueryVariants() {
        SearchResponse search = new SearchResponse(new SearchResponse.ResultCategories(null));
        RelationsResponse relations = new RelationsResponse(List.of(), null, null, null);
        ThreadsResponse threads = new ThreadsResponse(List.of(), null);
        codec.values.put(SearchResponse.class, search);
        codec.values.put(RelationsResponse.class, relations);
        codec.values.put(ThreadsResponse.class, threads);
        MessageSearchManagementImpl management = management();

        assertThat(management.search(new SearchRequest(new SearchRequest.Categories(null)), "batch token"))
                .isEqualTo(search);
        assertThat(transport.request.url().getRawQuery()).isEqualTo("next_batch=batch%20token");
        assertThat(management.getRelations(new RoomId("!room:example.org"), new EventId("$event"), null, null, null,
                null, null)).isEqualTo(relations);
        assertThat(transport.request.url().getRawPath()).endsWith("/relations/%24event");
        management.getRelations(new RoomId("!room:example.org"), new EventId("$event"), "m.annotation", "m.reaction",
                "start", "end", 10);
        assertThat(transport.request.url().getRawPath()).endsWith("/relations/%24event/m.annotation/m.reaction");
        assertThat(transport.request.url().getRawQuery()).contains("from=start", "to=end", "limit=10");
        RoomId roomId = new RoomId("!room:example.org");
        EventId eventId = new EventId("$event");
        assertThatThrownBy(() -> {
            management.getRelations(roomId, eventId, null, "m.reaction", null, null, null);
        }).isInstanceOf(IllegalArgumentException.class);
        assertThat(management.getThreads(new RoomId("!room:example.org"), "cursor", 4)).isEqualTo(threads);
        assertThat(transport.request.url().getRawQuery()).contains("from=cursor", "limit=4");
        management.getThreads(new RoomId("!room:example.org"), null, null);
        assertThat(transport.request.url().getRawQuery()).isNull();
    }

    @Test
    void mapsEndpointFailures() {
        MessageSearchManagementImpl management = management();
        failWithForbidden();
        RoomId roomId = new RoomId("!room:example.org");
        assertThatThrownBy(() -> {
            management.getThreads(roomId, null, null);
        }).isInstanceOf(ForbiddenMatrixException.class);
        SearchRequest request = new SearchRequest(new SearchRequest.Categories(null));
        assertThatThrownBy(() -> {
            management.search(request, null);
        }).isInstanceOf(ForbiddenMatrixException.class);
    }
}
