package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;

import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.HttpRequest;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.UserId;

abstract class ManagementTestSupport {
    static final URI BASE_URI = URI.create("https://matrix.example");
    final RecordingTransport transport = new RecordingTransport();
    final TestCodec codec = new TestCodec();
    final MatrixAuthentication authentication = new MatrixAuthentication() {
        @Override
        public boolean isAuthenticated() {
            return true;
        }

        @Override
        public Map<String, String> buildAuthenticationHeaders(boolean required) {
            return Map.of("Authorization", "Bearer test");
        }

        @Override
        public UserId userId() {
            return new UserId("@alice:example.org");
        }
    };

    @BeforeEach
    void initializeErrorBody() {
        codec.values.put(ErrorBody.class, new ErrorBody("M_FORBIDDEN", "denied", null));
    }

    static final class RecordingTransport implements HttpTransport {
        HttpRequest request;
        HttpResponse response = new HttpResponse(200, Map.of(), "ok");

        @Override
        public HttpResponse execute(HttpRequest request) {
            this.request = request;
            return response;
        }

        @Override
        public CompletableFuture<HttpResponse> executeAsync(HttpRequest request) {
            this.request = request;
            return CompletableFuture.completedFuture(response);
        }
    }

    static final class TestCodec implements JsonCodec {
        final Map<Class<?>, Object> values = new HashMap<>();

        @Override
        public <T> T deserialize(String json, Class<T> type) {
            return type.cast(values.get(type));
        }

        @Override
        public <T> String serialize(T value) {
            return "{}";
        }
    }

    void assertPath(String path) {
        assertThat(transport.request.url().getRawPath()).isEqualTo(path);
    }

    void failWithForbidden() {
        transport.response = new HttpResponse(403, Map.of(), "error");
    }
}
