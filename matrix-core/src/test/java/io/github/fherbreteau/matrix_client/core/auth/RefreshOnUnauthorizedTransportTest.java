package io.github.fherbreteau.matrix_client.core.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import java.util.concurrent.CompletionException;

class RefreshOnUnauthorizedTransportTest {

    @Test
    void closesDelegate() {
        AtomicInteger closeCount = new AtomicInteger();
        Transport delegate = new Transport() {
            @Override
            public void close() {
                closeCount.incrementAndGet();
            }

            @Override
            public Response execute(Request request) {
                throw new AssertionError("Unexpected request");
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                throw new AssertionError("Unexpected request");
            }
        };
        JsonCodec codec = codec();
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        Transport wrapper = RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);

        wrapper.close();

        assertThat(closeCount).hasValue(1);
    }

    private static final URI URI_VALUE = URI.create("https://matrix.example/_matrix/client/v3/test");

    @Test
    void refreshesAndRetriesUnknownTokenOnceSynchronously() {
        JsonCodec codec = codec();
        RecordingTransport delegate = new RecordingTransport();
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        authentication.buildAuthenticationHeaders(true);
        Transport transport = RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);
        URI uri = URI.create("https://matrix.example/_matrix/client/v3/account/whoami");

        Response response = transport.get(uri, authentication.buildAuthenticationHeaders(true));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(delegate.requests).hasSize(4);
        assertThat(delegate.requests.get(1).headers()).containsEntry("Authorization", "Bearer old-token");
        assertThat(delegate.requests.get(3).headers()).containsEntry("Authorization", "Bearer new-token");
        assertThat(delegate.requests.get(3).url()).isEqualTo(uri);
    }

    @Test
    void refreshesAndRetriesUnknownTokenAsynchronously() {
        JsonCodec codec = codec();
        RecordingTransport delegate = new RecordingTransport();
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        authentication.buildAuthenticationHeaders(true);
        Transport transport = RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);
        URI uri = URI.create("https://matrix.example/_matrix/client/v3/account/whoami");

        Response response = transport.getAsync(uri, authentication.buildAuthenticationHeaders(true)).join();

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(delegate.requests).hasSize(4);
        assertThat(delegate.requests.get(3).headers()).containsEntry("Authorization", "Bearer new-token");
    }

    @Test
    void leavesOtherAuthenticationStrategiesAndNonUnknownTokenResponsesUntouched() {
        JsonCodec codec = codec();
        ScriptedRecordingTransport delegate = new ScriptedRecordingTransport(new Response(401, Map.of(), "not-json"),
                new Response(401, Map.of(), "other-error"), new Response(200, Map.of(), ""),
                new Response(401, Map.of(), "unknown"));
        MatrixAuthentication fixedAuthentication = new FixedTokenAuthenticationProvider("@alice:example.org", "token")
                .create(URI.create("https://matrix.example"), codec, delegate);

        assertThat(RefreshOnUnauthorizedTransport.wrap(delegate, fixedAuthentication, codec)).isSameAs(delegate);

        LoginMatrixAuthentication loginAuthentication = new LoginMatrixAuthentication(
                URI.create("https://matrix.example"), codec, delegate,
                new LoginAuthenticationProvider("alice", "password", true));
        Transport wrapper = RefreshOnUnauthorizedTransport.wrap(delegate, loginAuthentication, codec);
        for (int i = 0; i < 4; i++) {
            assertThat(wrapper.get(URI_VALUE, Map.of())).isSameAs(delegate.responses.get(i));
        }
        assertThat(delegate.requests).hasSize(4);
    }

    @Test
    void doesNotRefreshWithoutAValidMatchingSessionOrWhenRefreshIsDisabled() {
        JsonCodec codec = codec();
        ScriptedRecordingTransport delegate = new ScriptedRecordingTransport(new Response(401, Map.of(), "unknown"));
        LoginMatrixAuthentication refreshing = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        Transport wrapper = RefreshOnUnauthorizedTransport.wrap(delegate, refreshing, codec);

        assertThat(wrapper.get(URI_VALUE, Map.of())).isSameAs(delegate.responses.getFirst());
        assertThat(delegate.requests).hasSize(1);

        ScriptedRecordingTransport noRefreshDelegate = new ScriptedRecordingTransport(
                new Response(401, Map.of(), "unknown"));
        LoginMatrixAuthentication noRefresh = new LoginMatrixAuthentication(URI.create("https://matrix.example"), codec,
                noRefreshDelegate, new LoginAuthenticationProvider("alice", "password", false));
        assertThat(RefreshOnUnauthorizedTransport.wrap(noRefreshDelegate, noRefresh, codec).get(URI_VALUE,
                Map.of("Authorization", "Bearer token"))).isSameAs(noRefreshDelegate.responses.getFirst());
        assertThat(noRefreshDelegate.requests).hasSize(1);
    }

    @Test
    void preservesRequestPropertiesWhenRetryingAndReturnsRetryResponse() {
        JsonCodec codec = codec();
        ScriptedRecordingTransport delegate = new ScriptedRecordingTransport(new Response(200, Map.of(), "login"),
                new Response(401, Map.of(), "unknown"), new Response(200, Map.of(), "refresh"),
                new Response(200, Map.of(), "retried"));
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        Transport wrapper = RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);
        Request request = new Request(Method.PUT, URI_VALUE,
                Map.of("Authorization", headers.get("Authorization"), "X-Test", "value"), null, new byte[] { 1, 2 });

        Response result = wrapper.execute(request);

        assertThat(result.body()).isEqualTo("retried");
        assertThat(delegate.requests).hasSize(4);
        Request retry = delegate.requests.get(3);
        assertThat(retry.method()).isEqualTo(Method.PUT);
        assertThat(retry.url()).isEqualTo(URI_VALUE);
        assertThat(retry.body()).isNull();
        assertThat(retry.binaryBody()).containsExactly(1, 2);
        assertThat(retry.headers()).containsEntry("X-Test", "value").containsEntry("Authorization", "Bearer new-token");
    }

    @Test
    void asynchronouslyReturnsOriginalResponseWhenNoRefreshMatchesAndRetriesWhenRefreshMatches() {
        JsonCodec codec = codec();
        ScriptedRecordingTransport noRefreshTransport = new ScriptedRecordingTransport(
                new Response(401, Map.of(), "unknown"));
        LoginMatrixAuthentication noSession = new LoginMatrixAuthentication(URI.create("https://matrix.example"), codec,
                noRefreshTransport, new LoginAuthenticationProvider("alice", "password", true));
        Transport noSessionWrapper = RefreshOnUnauthorizedTransport.wrap(noRefreshTransport, noSession, codec);
        assertThat(noSessionWrapper.getAsync(URI_VALUE, Map.of()).join())
                .isSameAs(noRefreshTransport.responses.getFirst());
        assertThat(noRefreshTransport.requests).hasSize(1);

        ScriptedRecordingTransport delegate = new ScriptedRecordingTransport(new Response(200, Map.of(), "login"),
                new Response(401, Map.of(), "unknown"), new Response(200, Map.of(), "refresh"),
                new Response(200, Map.of(), "retried"));
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        Transport wrapper = RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);

        assertThat(wrapper.getAsync(URI_VALUE, headers).join().body()).isEqualTo("retried");
        assertThat(delegate.requests).hasSize(4);
        assertThat(delegate.requests.getLast().headers()).containsEntry("Authorization", "Bearer new-token");
    }

    @Test
    void propagatesSynchronousAndAsynchronousTransportFailures() {
        RuntimeException failure = new IllegalStateException("transport failed");
        Transport broken = new Transport() {
            @Override
            public Response execute(Request request) {
                throw failure;
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                return CompletableFuture.failedFuture(failure);
            }
        };
        JsonCodec codec = codec();
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, broken, new LoginAuthenticationProvider("alice", "password", true));
        Transport wrapper = RefreshOnUnauthorizedTransport.wrap(broken, authentication, codec);

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> wrapper.get(URI_VALUE, Map.of()))
                .withMessage("transport failed");
        CompletableFuture<Response> asyncResult = wrapper.getAsync(URI_VALUE, Map.of());
        assertThatExceptionOfType(CompletionException.class).isThrownBy(asyncResult::join).withCause(failure);
    }

    private static JsonCodec codec() {
        return new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                if (type == LoginResponse.class) {
                    return type.cast(new LoginResponse("old-token", UserId.of("@alice:example.org"), "refresh-token",
                            null, DeviceId.of("DEVICE"), null, null));
                }
                if (type == RefreshResponse.class) {
                    return type.cast(new RefreshResponse("new-token", null, "new-refresh-token"));
                }
                if (type == ErrorBody.class) {
                    if ("unknown".equals(json)) {
                        return type.cast(new ErrorBody("M_UNKNOWN_TOKEN", "Unknown token", null));
                    }
                    if ("other-error".equals(json)) {
                        return type.cast(new ErrorBody("M_FORBIDDEN", "Forbidden", null));
                    }
                    throw new IllegalArgumentException(json);
                }
                throw new IllegalArgumentException(type.getName() + ": " + json);
            }

            @Override
            public <T> T deserialize(String json, TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return "request";
            }
        };
    }

    private static final class RecordingTransport implements Transport {

        private final List<Request> requests = new ArrayList<>();

        @Override
        public Response execute(Request request) {
            requests.add(request);
            if (request.url().getPath().endsWith("/login")) {
                return new Response(200, Map.of(), "login");
            }
            if (request.url().getPath().endsWith("/refresh")) {
                return new Response(200, Map.of(), "refresh");
            }
            if (request.headers().get("Authorization").equals("Bearer old-token")) {
                return new Response(401, Map.of(), "unknown");
            }
            return new Response(200, Map.of(), "ok");
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return CompletableFuture.completedFuture(execute(request));
        }
    }

    private static final class ScriptedRecordingTransport implements Transport {

        private final Queue<Response> queuedResponses = new ArrayDeque<>();
        private final List<Request> requests = new ArrayList<>();
        private final List<Response> responses = new ArrayList<>();

        private ScriptedRecordingTransport(Response... responses) {
            this.responses.addAll(List.of(responses));
            queuedResponses.addAll(List.of(responses));
        }

        @Override
        public Response execute(Request request) {
            requests.add(request);
            Response response = queuedResponses.poll();
            if (response == null) {
                throw new IllegalStateException("No response configured");
            }
            return response;
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            try {
                return CompletableFuture.completedFuture(execute(request));
            } catch (RuntimeException failure) {
                return CompletableFuture.failedFuture(failure);
            }
        }
    }
}
