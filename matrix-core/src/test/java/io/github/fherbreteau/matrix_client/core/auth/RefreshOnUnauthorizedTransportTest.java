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

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.HttpMethod;
import io.github.fherbreteau.matrix_client.core.transport.HttpRequest;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;

class RefreshOnUnauthorizedTransportTest {

    private static final URI URI_VALUE = URI.create("https://matrix.example/_matrix/client/v3/test");

    @Test
    void refreshesAndRetriesUnknownTokenOnceSynchronously() {
        JsonCodec codec = codec();
        RecordingTransport delegate = new RecordingTransport();
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        authentication.buildAuthenticationHeaders(true);
        HttpTransport transport = RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);
        URI uri = URI.create("https://matrix.example/_matrix/client/v3/account/whoami");

        HttpResponse response = transport.get(uri, authentication.buildAuthenticationHeaders(true));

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
        HttpTransport transport = RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);
        URI uri = URI.create("https://matrix.example/_matrix/client/v3/account/whoami");

        HttpResponse response = transport.getAsync(uri, authentication.buildAuthenticationHeaders(true)).join();

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(delegate.requests).hasSize(4);
        assertThat(delegate.requests.get(3).headers()).containsEntry("Authorization", "Bearer new-token");
    }

    @Test
    void leavesOtherAuthenticationStrategiesAndNonUnknownTokenResponsesUntouched() {
        JsonCodec codec = codec();
        ScriptedRecordingTransport delegate = new ScriptedRecordingTransport(
                new HttpResponse(401, Map.of(), "not-json"), new HttpResponse(401, Map.of(), "other-error"),
                new HttpResponse(200, Map.of(), ""), new HttpResponse(401, Map.of(), "unknown"));
        MatrixAuthentication fixedAuthentication = new FixedTokenAuthenticationProvider("@alice:example.org", "token")
                .create(URI.create("https://matrix.example"), codec, delegate);

        assertThat(RefreshOnUnauthorizedTransport.wrap(delegate, fixedAuthentication, codec)).isSameAs(delegate);

        LoginMatrixAuthentication loginAuthentication = new LoginMatrixAuthentication(
                URI.create("https://matrix.example"), codec, delegate,
                new LoginAuthenticationProvider("alice", "password", true));
        HttpTransport wrapper = RefreshOnUnauthorizedTransport.wrap(delegate, loginAuthentication, codec);
        for (int i = 0; i < 4; i++) {
            assertThat(wrapper.get(URI_VALUE, Map.of())).isSameAs(delegate.responses.get(i));
        }
        assertThat(delegate.requests).hasSize(4);
    }

    @Test
    void doesNotRefreshWithoutAValidMatchingSessionOrWhenRefreshIsDisabled() {
        JsonCodec codec = codec();
        ScriptedRecordingTransport delegate = new ScriptedRecordingTransport(
                new HttpResponse(401, Map.of(), "unknown"));
        LoginMatrixAuthentication refreshing = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        HttpTransport wrapper = RefreshOnUnauthorizedTransport.wrap(delegate, refreshing, codec);

        assertThat(wrapper.get(URI_VALUE, Map.of())).isSameAs(delegate.responses.getFirst());
        assertThat(delegate.requests).hasSize(1);

        ScriptedRecordingTransport noRefreshDelegate = new ScriptedRecordingTransport(
                new HttpResponse(401, Map.of(), "unknown"));
        LoginMatrixAuthentication noRefresh = new LoginMatrixAuthentication(URI.create("https://matrix.example"), codec,
                noRefreshDelegate, new LoginAuthenticationProvider("alice", "password", false));
        assertThat(RefreshOnUnauthorizedTransport.wrap(noRefreshDelegate, noRefresh, codec).get(URI_VALUE,
                Map.of("Authorization", "Bearer token"))).isSameAs(noRefreshDelegate.responses.getFirst());
        assertThat(noRefreshDelegate.requests).hasSize(1);
    }

    @Test
    void preservesRequestPropertiesWhenRetryingAndReturnsRetryResponse() {
        JsonCodec codec = codec();
        ScriptedRecordingTransport delegate = new ScriptedRecordingTransport(new HttpResponse(200, Map.of(), "login"),
                new HttpResponse(401, Map.of(), "unknown"), new HttpResponse(200, Map.of(), "refresh"),
                new HttpResponse(200, Map.of(), "retried"));
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        HttpTransport wrapper = RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);
        HttpRequest request = new HttpRequest(HttpMethod.PUT, URI_VALUE,
                Map.of("Authorization", headers.get("Authorization"), "X-Test", "value"), null, new byte[] { 1, 2 });

        HttpResponse result = wrapper.execute(request);

        assertThat(result.body()).isEqualTo("retried");
        assertThat(delegate.requests).hasSize(4);
        HttpRequest retry = delegate.requests.get(3);
        assertThat(retry.method()).isEqualTo(HttpMethod.PUT);
        assertThat(retry.url()).isEqualTo(URI_VALUE);
        assertThat(retry.body()).isNull();
        assertThat(retry.binaryBody()).containsExactly(1, 2);
        assertThat(retry.headers()).containsEntry("X-Test", "value").containsEntry("Authorization", "Bearer new-token");
    }

    @Test
    void asynchronouslyReturnsOriginalResponseWhenNoRefreshMatchesAndRetriesWhenRefreshMatches() {
        JsonCodec codec = codec();
        ScriptedRecordingTransport noRefreshTransport = new ScriptedRecordingTransport(
                new HttpResponse(401, Map.of(), "unknown"));
        LoginMatrixAuthentication noSession = new LoginMatrixAuthentication(URI.create("https://matrix.example"), codec,
                noRefreshTransport, new LoginAuthenticationProvider("alice", "password", true));
        HttpTransport noSessionWrapper = RefreshOnUnauthorizedTransport.wrap(noRefreshTransport, noSession, codec);
        assertThat(noSessionWrapper.getAsync(URI_VALUE, Map.of()).join())
                .isSameAs(noRefreshTransport.responses.getFirst());
        assertThat(noRefreshTransport.requests).hasSize(1);

        ScriptedRecordingTransport delegate = new ScriptedRecordingTransport(new HttpResponse(200, Map.of(), "login"),
                new HttpResponse(401, Map.of(), "unknown"), new HttpResponse(200, Map.of(), "refresh"),
                new HttpResponse(200, Map.of(), "retried"));
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, delegate, new LoginAuthenticationProvider("alice", "password", true));
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        HttpTransport wrapper = RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);

        assertThat(wrapper.getAsync(URI_VALUE, headers).join().body()).isEqualTo("retried");
        assertThat(delegate.requests).hasSize(4);
        assertThat(delegate.requests.getLast().headers()).containsEntry("Authorization", "Bearer new-token");
    }

    @Test
    void propagatesSynchronousAndAsynchronousTransportFailures() {
        RuntimeException failure = new IllegalStateException("transport failed");
        HttpTransport broken = new HttpTransport() {
            @Override
            public HttpResponse execute(HttpRequest request) {
                throw failure;
            }

            @Override
            public CompletableFuture<HttpResponse> executeAsync(HttpRequest request) {
                return CompletableFuture.failedFuture(failure);
            }
        };
        JsonCodec codec = codec();
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(URI.create("https://matrix.example"),
                codec, broken, new LoginAuthenticationProvider("alice", "password", true));
        HttpTransport wrapper = RefreshOnUnauthorizedTransport.wrap(broken, authentication, codec);

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> wrapper.get(URI_VALUE, Map.of()))
                .withMessage("transport failed");
        assertThatExceptionOfType(java.util.concurrent.CompletionException.class)
                .isThrownBy(() -> wrapper.getAsync(URI_VALUE, Map.of()).join()).withCause(failure);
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
            public <T> String serialize(T value) {
                return "request";
            }
        };
    }

    private static final class RecordingTransport implements HttpTransport {

        private final List<HttpRequest> requests = new ArrayList<>();

        @Override
        public HttpResponse execute(HttpRequest request) {
            requests.add(request);
            if (request.url().getPath().endsWith("/login")) {
                return new HttpResponse(200, Map.of(), "login");
            }
            if (request.url().getPath().endsWith("/refresh")) {
                return new HttpResponse(200, Map.of(), "refresh");
            }
            if (request.headers().get("Authorization").equals("Bearer old-token")) {
                return new HttpResponse(401, Map.of(), "unknown");
            }
            return new HttpResponse(200, Map.of(), "ok");
        }

        @Override
        public CompletableFuture<HttpResponse> executeAsync(HttpRequest request) {
            return CompletableFuture.completedFuture(execute(request));
        }
    }

    private static final class ScriptedRecordingTransport implements HttpTransport {

        private final Queue<HttpResponse> queuedResponses = new ArrayDeque<>();
        private final List<HttpRequest> requests = new ArrayList<>();
        private final List<HttpResponse> responses = new ArrayList<>();

        private ScriptedRecordingTransport(HttpResponse... responses) {
            this.responses.addAll(List.of(responses));
            queuedResponses.addAll(List.of(responses));
        }

        @Override
        public HttpResponse execute(HttpRequest request) {
            requests.add(request);
            HttpResponse response = queuedResponses.poll();
            if (response == null) {
                throw new IllegalStateException("No response configured");
            }
            return response;
        }

        @Override
        public CompletableFuture<HttpResponse> executeAsync(HttpRequest request) {
            try {
                return CompletableFuture.completedFuture(execute(request));
            } catch (RuntimeException failure) {
                return CompletableFuture.failedFuture(failure);
            }
        }
    }
}
