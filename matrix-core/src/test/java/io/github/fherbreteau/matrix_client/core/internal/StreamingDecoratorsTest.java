package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.auth.RefreshOnUnauthorizedTransport;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

class StreamingDecoratorsTest extends ManagementTestSupport {

    private static final URI URL = URI.create("https://matrix.example/_matrix/client/v1/media/download/a/b");

    private final StreamingTransportTester delegate = new StreamingTransportTester();

    @BeforeEach
    void answerAuthentication() {
        codec.values.put(ErrorBody.class, new ErrorBody("M_UNKNOWN_TOKEN", "expired", null));
        codec.values.put(LoginResponse.class, new LoginResponse("old-token", UserId.of("@alice:example.org"),
                "refresh-token", null, DeviceId.of("DEVICE"), null, null));
        codec.values.put(RefreshResponse.class, new RefreshResponse("new-token", null, "next-refresh-token"));
        codec.values.put(VersionsResponse.class, new VersionsResponse(Map.of(), List.of("v1.11")));
    }

    private static StreamingRequest get(URI url, Map<String, String> headers) {
        return new StreamingRequest(Method.GET, url, headers, null, -1);
    }

    @Test
    void assertsTheIdentityOnAuthenticatedStreamingRequests() {
        assertsTheIdentityOnAuthenticatedStreamingRequests(false);
    }

    @Test
    void assertsTheIdentityOnAuthenticatedStreamingRequestsAsynchronously() {
        assertsTheIdentityOnAuthenticatedStreamingRequests(true);
    }

    private void assertsTheIdentityOnAuthenticatedStreamingRequests(boolean async) {
        Transport transport = IdentityTransport.wrap(delegate,
                RequestIdentity.virtualUser(UserId.of("@bob:example.org"), DeviceId.of("BOT")));
        delegate.answer(200, "data");
        delegate.answer(200, "data");

        assertThat(transport.supportsStreaming()).isTrue();
        send(transport, get(URL, Map.of("Authorization", "Bearer as")), async);
        send(transport, get(URL, Map.of()), async);

        assertThat(delegate.requests.getFirst().url().getRawQuery())
                .isEqualTo("user_id=%40bob%3Aexample.org&device_id=BOT");
        assertThat(delegate.requests.getLast().url()).isEqualTo(URL);
    }

    @Test
    void readsTheServerVersionsAfterAStreamedLogin() throws IOException {
        readsTheServerVersionsAfterAStreamedLogin(false);
    }

    @Test
    void readsTheServerVersionsAfterAStreamedLoginAsynchronously() throws IOException {
        readsTheServerVersionsAfterAStreamedLogin(true);
    }

    private void readsTheServerVersionsAfterAStreamedLogin(boolean async) throws IOException {
        LoginAwareTransport transport = new LoginAwareTransport(delegate, codec,
                new ServerCompatibility(BASE_URI, codec, delegate));
        URI login = URI.create("https://matrix.example/_matrix/client/v3/login");
        delegate.answer(200, "session");

        assertThat(transport.supportsStreaming()).isTrue();
        StreamingResponse response = send(transport, new StreamingRequest(Method.POST, login, Map.of(), null, -1),
                async);

        assertThat(delegate.bufferedRequests).singleElement()
                .satisfies(request -> assertThat(request.url().getPath()).endsWith("/_matrix/client/versions"));
        assertThat(new String(response.body().readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("session");
    }

    @Test
    void refreshesAndSendsAgainARequestWithoutBody() {
        refreshesAndSendsAgainARequestWithoutBody(false);
    }

    @Test
    void refreshesAndSendsAgainARequestWithoutBodyAsynchronously() {
        refreshesAndSendsAgainARequestWithoutBody(true);
    }

    private void refreshesAndSendsAgainARequestWithoutBody(boolean async) {
        Transport transport = authenticatedTransport();
        StreamingTransportTester.Body refused = delegate.answer(401, "expired");
        delegate.answer(200, "data");

        StreamingResponse response = send(transport, get(URL, Map.of("Authorization", "Bearer old-token")), async);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(refused.closed).isTrue();
        assertThat(delegate.requests).hasSize(2);
        assertThat(delegate.requests.getLast().headers()).containsEntry("Authorization", "Bearer new-token");
    }

    @Test
    void refreshesButNeverSendsAStreamedBodyTwice() throws IOException {
        refreshesButNeverSendsAStreamedBodyTwice(false);
    }

    @Test
    void refreshesButNeverSendsAStreamedBodyTwiceAsynchronously() throws IOException {
        refreshesButNeverSendsAStreamedBodyTwice(true);
    }

    private void refreshesButNeverSendsAStreamedBodyTwice(boolean async) throws IOException {
        Transport transport = authenticatedTransport();
        delegate.answer(401, "expired");
        StreamingRequest upload = new StreamingRequest(Method.POST, URL, Map.of("Authorization", "Bearer old-token"),
                new StreamingTransportTester.Body("content"), 7);

        StreamingResponse response = send(transport, upload, async);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(new String(response.body().readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("expired");
        assertThat(delegate.requests).hasSize(1);
        assertThat(delegate.sentBodies).containsExactly("content");
        assertThat(delegate.bufferedRequests)
                .anyMatch(request -> request.url().getPath().endsWith("/_matrix/client/v3/refresh"));
    }

    @Test
    void returnsOtherUnauthorizedResponses() {
        returnsOtherUnauthorizedResponses(false);
    }

    @Test
    void returnsOtherUnauthorizedResponsesAsynchronously() {
        returnsOtherUnauthorizedResponses(true);
    }

    private void returnsOtherUnauthorizedResponses(boolean async) {
        Transport transport = authenticatedTransport();
        codec.values.put(ErrorBody.class, new ErrorBody("M_FORBIDDEN", "denied", null));
        delegate.answer(401, "denied");

        assertThat(send(transport, get(URL, Map.of("Authorization", "Bearer old-token")), async).statusCode())
                .isEqualTo(401);
        assertThat(delegate.requests).hasSize(1);
    }

    @Test
    void closesAResponseWhoseFutureWasCancelled() {
        CompletableFuture<StreamingResponse> following = new CompletableFuture<>() {
            @Override
            public boolean cancel(boolean mayInterruptIfRunning) {
                // The exchange completes despite the cancellation.
                return false;
            }
        };
        CompletableFuture<StreamingResponse> result = Futures.compose(CompletableFuture.completedFuture("go"),
                value -> following);
        result.cancel(true);
        StreamingTransportTester.Body body = new StreamingTransportTester.Body("data");

        following.complete(new StreamingResponse(200, Map.of(), body));

        assertThat(body.closed).isTrue();
    }

    @Test
    void readsAndClosesTheResponseEvenWhenCancelledBeforeTheReadStarts() {
        List<Runnable> pending = new ArrayList<>();
        StreamingTransportTester.Body body = new StreamingTransportTester.Body("data");
        StreamingResponse response = new StreamingResponse(401, Map.of(), body);

        CompletableFuture<Response> result = StreamedBodies.readAsync(() -> StreamedBodies.buffer(response),
                pending::add);
        result.cancel(true);
        pending.forEach(Runnable::run);

        assertThat(body.closed).isTrue();
    }

    private Transport authenticatedTransport() {
        delegate.buffered = request -> new Response(200, Map.of(), "ok");
        MatrixAuthentication authentication = MatrixAuthenticationProvider
                .withUsernamePassword("alice", "password", true).create(BASE_URI, codec, delegate);
        authentication.buildAuthenticationHeaders(true);
        return RefreshOnUnauthorizedTransport.wrap(delegate, authentication, codec);
    }

    private static StreamingResponse send(Transport transport, StreamingRequest request, boolean async) {
        return async ? transport.executeStreamingAsync(request).join() : transport.executeStreaming(request);
    }
}
