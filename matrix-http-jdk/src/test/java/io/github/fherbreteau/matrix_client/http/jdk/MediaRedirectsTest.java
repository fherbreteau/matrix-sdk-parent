package io.github.fherbreteau.matrix_client.http.jdk;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpRequest;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class MediaRedirectsTest {

    private static final String SOURCE = "https://example.org/_matrix/client/v1/media/download/example.org/id";

    private static Optional<HttpRequest> follow(String location) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(SOURCE)).header("Authorization", "Bearer secret")
                .build();
        return MediaRedirects.next(new StubHttpResponse<>(307, request, Map.of("Location", location), null), 0);
    }

    @Test
    void refusesToDowngradeToHttp() {
        assertThat(follow("http://example.org/file")).isEmpty();
        assertThat(follow("http://cdn.example.org/file")).isEmpty();
    }

    @Test
    void treatsTheDefaultPortAsTheSameOrigin() {
        assertThat(follow("https://EXAMPLE.org:443/file")).hasValueSatisfying(
                request -> assertThat(request.headers().firstValue("Authorization")).contains("Bearer secret"));
        assertThat(follow("https://example.org:8443/file"))
                .hasValueSatisfying(request -> assertThat(request.headers().firstValue("Authorization")).isEmpty());
    }
}
