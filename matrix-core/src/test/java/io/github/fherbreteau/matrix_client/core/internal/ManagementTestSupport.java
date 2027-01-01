package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;

import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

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

    static final class RecordingTransport implements Transport {
        Request request;
        Response response = new Response(200, Map.of(), "ok");
        /** Responses returned first, in order. */
        final Deque<Response> queued = new ArrayDeque<>();

        @Override
        public Response execute(Request request) {
            this.request = request;
            return queued.isEmpty() ? response : queued.poll();
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            this.request = request;
            return CompletableFuture.completedFuture(response);
        }
    }

    static final class TestCodec implements JsonCodec {
        final Map<Class<?>, Object> values = new HashMap<>();
        final List<Object> serialized = new ArrayList<>();

        @Override
        public <T> T deserialize(String json, Class<T> type) {
            return type.cast(values.get(type));
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T deserialize(String json, TypeRef<T> type) {
            Type captured = type.type();
            Class<?> rawType = captured instanceof ParameterizedType parameterized
                    ? (Class<?>) parameterized.getRawType()
                    : (Class<?>) captured;
            return (T) values.get(rawType);
        }

        @Override
        public <T> String serialize(T value) {
            serialized.add(value);
            return "{}";
        }

        @Override
        public <T> String serialize(T value, JsonSerializationMode mode) {
            return serialize(value);
        }
    }

    void assertPath(String path) {
        assertThat(transport.request.url().getRawPath()).isEqualTo(path);
    }

    void failWithForbidden() {
        transport.response = new Response(403, Map.of(), "error");
    }
}
