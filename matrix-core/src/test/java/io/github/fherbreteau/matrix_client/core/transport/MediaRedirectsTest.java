package io.github.fherbreteau.matrix_client.core.transport;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class MediaRedirectsTest {

    private static final URI SOURCE = URI.create("https://example.org/_matrix/client/v1/media/download/example.org/id");

    private static Optional<URI> follow(String location) {
        return MediaRedirects.target(Method.GET, SOURCE, 307, location, 0);
    }

    @Test
    void followsOnlyMediaGetRequests() {
        assertThat(follow("/file")).contains(URI.create("https://example.org/file"));
        assertThat(MediaRedirects.target(Method.POST, SOURCE, 307, "/file", 0)).isEmpty();
        assertThat(MediaRedirects.target(Method.GET,
                URI.create("https://example.org/_matrix/client/v3/login/sso/redirect"), 302, "/file", 0)).isEmpty();
        assertThat(MediaRedirects.target(Method.GET,
                URI.create("https://example.org/_matrix/media/v3/thumbnail/example.org/id"), 308, "/file", 0))
                .isPresent();
    }

    @Test
    void appliesTheStatusAndHopLimits() {
        assertThat(MediaRedirects.target(Method.GET, SOURCE, 300, "/file", 0)).isEmpty();
        assertThat(MediaRedirects.target(Method.GET, URI.create("https://cdn.example.org/file"), 307, "/other", 4))
                .isPresent();
        assertThat(MediaRedirects.target(Method.GET, SOURCE, 307, "/file", 5)).isEmpty();
    }

    @Test
    void refusesUnusableOrInsecureLocations() {
        assertThat(follow(null)).isEmpty();
        assertThat(follow("http://[invalid")).isEmpty();
        assertThat(follow("ftp://example.org/file")).isEmpty();
        assertThat(follow("mailto:someone@example.org")).isEmpty();
        assertThat(follow("http://example.org/file")).isEmpty();
    }

    @Test
    void dropsCredentialsWhenTheOriginChanges() {
        URI same = URI.create("https://EXAMPLE.org:443/file");
        URI other = URI.create("https://example.org:8443/file");

        assertThat(MediaRedirects.forwards("Authorization", SOURCE, same)).isTrue();
        assertThat(MediaRedirects.forwards("authorization", SOURCE, other)).isFalse();
        assertThat(MediaRedirects.forwards("Cookie", SOURCE, URI.create("https://cdn.example.org/file"))).isFalse();
        assertThat(MediaRedirects.forwards("Accept", SOURCE, other)).isTrue();
    }
}
