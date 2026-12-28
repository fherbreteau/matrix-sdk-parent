package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.junit.jupiter.api.Test;

class UriBuilderTest {

    @Test
    void joinsLeadingSlashPathToBaseWithoutDoubleSlash() {
        URI uri = UriBuilder.fromBase(URI.create("https://example.org/prefix///"))
                .path("/_matrix/client/v3/rooms/{roomId}", "!room:example.org").build();

        assertThat(uri)
                .isEqualTo(URI.create("https://example.org/prefix/_matrix/client/v3/rooms/%21room%3Aexample.org"));
    }

    @Test
    void joinsPathWhenBaseHasNoTrailingSlash() {
        URI uri = UriBuilder.fromBase(URI.create("https://example.org")).path("/_matrix/client/versions").build();

        assertThat(uri).isEqualTo(URI.create("https://example.org/_matrix/client/versions"));
    }

    @Test
    void keepsTheTrailingSlashOfTheLastPathTemplate() {
        URI base = URI.create("https://example.org");

        assertThat(UriBuilder.fromBase(base).path("/_matrix/client/v3/pushrules/").queryParam("a", "b").build())
                .isEqualTo(URI.create("https://example.org/_matrix/client/v3/pushrules/?a=b"));
        assertThat(UriBuilder.fromBase(base).path("/prefix/").path("/{suffix}", "end").build())
                .isEqualTo(URI.create("https://example.org/prefix/end"));
    }

    @Test
    void omitsNullQueryParameters() {
        URI uri = UriBuilder.fromBase(URI.create("https://example.org")).path("/_matrix/client/v3/notifications")
                .queryParam("from", null).queryParam("limit", null).queryParam("only", null).build();

        assertThat(uri).isEqualTo(URI.create("https://example.org/_matrix/client/v3/notifications"));
    }
}
