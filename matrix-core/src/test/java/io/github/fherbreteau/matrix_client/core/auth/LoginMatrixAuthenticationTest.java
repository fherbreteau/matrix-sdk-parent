package io.github.fherbreteau.matrix_client.core.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnauthorizedMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import java.util.NoSuchElementException;
import java.util.concurrent.CompletionException;

class LoginMatrixAuthenticationTest {

    private static final URI BASE_URI = URI.create("https://matrix.example/base/");
    private static final LoginResponse INITIAL = session("old-token", "refresh-token");
    private static final LoginResponse REFRESHED = session("new-token", "next-refresh-token");

    @Test
    void sessionHolderAuthenticatesOnlyOnceAndClearsItsSession() {
        AtomicInteger providerCalls = new AtomicInteger();
        SessionHolder holder = new SessionHolder(() -> {
            providerCalls.incrementAndGet();
            return INITIAL;
        }, ignored -> REFRESHED);

        assertThat(holder.isAuthenticated()).isFalse();
        assertThat(holder.buildAuthenticationHeaders()).isEmpty();
        assertThat(holder.authenticate()).isSameAs(INITIAL);
        assertThat(holder.authenticate()).isSameAs(INITIAL);
        assertThat(providerCalls).hasValue(1);
        assertThat(holder.buildAuthenticationHeaders()).containsEntry("Authorization", "Bearer old-token");
        assertThat(holder.userId()).isEqualTo(INITIAL.userId());

        holder.clear();

        assertThat(holder.isAuthenticated()).isFalse();
        assertThat(holder.buildAuthenticationHeaders()).isEmpty();
        assertThatExceptionOfType(NoSuchElementException.class).isThrownBy(holder::userId);
    }

    @Test
    void sessionHolderRefreshesAndDoesNotRefreshAReplacedSession() {
        SessionHolder holder = new SessionHolder(() -> INITIAL, ignored -> REFRESHED);
        holder.authenticate();
        holder.refresh();

        assertThat(holder.currentSession()).isSameAs(REFRESHED);
        assertThat(holder.refreshIfCurrent(INITIAL)).isSameAs(REFRESHED);
    }

    @Test
    void sessionHolderSharesAnAsynchronousRefreshAndResetsAfterFailure() {
        SessionHolder holder = new SessionHolder(() -> INITIAL, ignored -> REFRESHED);
        holder.authenticate();
        CompletableFuture<LoginResponse> pendingRefresh = new CompletableFuture<>();
        AtomicInteger refreshCalls = new AtomicInteger();
        Function<LoginResponse, CompletableFuture<LoginResponse>> refresher = ignored -> {
            refreshCalls.incrementAndGet();
            return pendingRefresh;
        };

        CompletableFuture<LoginResponse> first = holder.refreshIfCurrentAsync(INITIAL, refresher);
        CompletableFuture<LoginResponse> second = holder.refreshIfCurrentAsync(INITIAL, refresher);
        assertThat(first).isSameAs(second);
        assertThat(refreshCalls).hasValue(1);
        pendingRefresh.complete(REFRESHED);
        assertThat(first.join()).isSameAs(REFRESHED);
        assertThat(holder.currentSession()).isSameAs(REFRESHED);
        assertThat(holder.refreshIfCurrentAsync(INITIAL, refresher).join()).isSameAs(REFRESHED);

        holder.clear();
        holder.authenticate();
        CompletableFuture<LoginResponse> failedRefresh = holder.refreshIfCurrentAsync(INITIAL,
                ignored -> CompletableFuture.failedFuture(new IllegalStateException("refresh failed")));
        assertThatExceptionOfType(CompletionException.class).isThrownBy(failedRefresh::join)
                .withCauseInstanceOf(IllegalStateException.class);
        assertThat(holder.currentSession()).isSameAs(INITIAL);
    }

    @Test
    void sessionHolderCompletesAsyncRefreshWhenRefresherThrowsImmediately() {
        SessionHolder holder = new SessionHolder(() -> INITIAL, ignored -> REFRESHED);
        holder.authenticate();

        CompletableFuture<LoginResponse> result = holder.refreshIfCurrentAsync(INITIAL, ignored -> {
            throw new IllegalStateException("refresh failed");
        });

        assertThatExceptionOfType(CompletionException.class).isThrownBy(result::join)
                .withCauseInstanceOf(IllegalStateException.class);
        assertThat(
                holder.refreshIfCurrentAsync(INITIAL, ignored -> CompletableFuture.completedFuture(REFRESHED)).join())
                .isSameAs(REFRESHED);
    }

    @Test
    void loginAuthenticationLogsInOnRequiredHeadersAndDoesNotRelogin() {
        RecordingTransport transport = new RecordingTransport(request -> new Response(200, Map.of(), "login"));
        LoginMatrixAuthentication authentication = authentication(transport, false, codec());

        assertThat(authentication.buildAuthenticationHeaders(false)).isEmpty();
        assertThat(authentication.isAuthenticated()).isFalse();
        assertThat(authentication.buildAuthenticationHeaders(true)).containsEntry("Authorization", "Bearer old-token");
        assertThat(authentication.buildAuthenticationHeaders(true)).containsEntry("Authorization", "Bearer old-token");
        assertThat(authentication.userId()).isEqualTo(INITIAL.userId());
        assertThat(transport.requests).hasSize(1);
        assertThat(transport.requests.getFirst().url())
                .isEqualTo(URI.create("https://matrix.example/base/_matrix/client/v3/login"));
    }

    @Test
    void loginAuthenticationSurfacesLoginAndRefreshErrors() {
        RecordingTransport loginFailure = new RecordingTransport(request -> new Response(401, Map.of(), "error"));
        LoginMatrixAuthentication failedLogin = authentication(loginFailure, true, codec());
        assertThatExceptionOfType(UnauthorizedMatrixException.class)
                .isThrownBy(() -> failedLogin.buildAuthenticationHeaders(true));

        RecordingTransport refreshFailure = new RecordingTransport(
                request -> request.url().getPath().endsWith("/login") ? new Response(200, Map.of(), "login")
                        : new Response(401, Map.of(), "error"));
        LoginMatrixAuthentication failedRefresh = authentication(refreshFailure, true, codec());
        Map<String, String> headers = failedRefresh.buildAuthenticationHeaders(true);
        assertThatExceptionOfType(UnauthorizedMatrixException.class)
                .isThrownBy(() -> failedRefresh.refreshIfUnauthorized(headers));
    }

    @Test
    void refreshRequiresTheCurrentBearerTokenAndReusesAnUnchangedRefreshToken() {
        RecordingTransport transport = new RecordingTransport(request -> new Response(200, Map.of(),
                request.url().getPath().endsWith("/login") ? "login" : "refresh"));
        LoginMatrixAuthentication authentication = authentication(transport, true, codec());
        Map<String, String> currentHeaders = authentication.buildAuthenticationHeaders(true);

        assertThat(authentication.refreshIfUnauthorized(Map.of("Authorization", "Bearer unrelated"))).isFalse();
        assertThat(authentication.refreshIfUnauthorized(Map.of("Authorization", "old-token"))).isFalse();
        assertThat(authentication.refreshIfUnauthorized(currentHeaders)).isTrue();
        assertThat(authentication.buildAuthenticationHeaders(false)).containsEntry("Authorization", "Bearer new-token");
        assertThat(authentication.refreshIfUnauthorized(currentHeaders)).isTrue();
        assertThat(transport.requests.stream().filter(request -> request.url().getPath().endsWith("/refresh")))
                .hasSize(1);
    }

    @Test
    void asynchronousUnauthorizedRefreshReturnsNullWhenItCannotRefresh() {
        RecordingTransport transport = new RecordingTransport(request -> new Response(200, Map.of(), "login"));
        LoginMatrixAuthentication authentication = authentication(transport, false, codec());
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);

        assertThat(authentication.refreshIfUnauthorizedAsync(headers).join()).isNull();
        assertThat(authentication.refreshIfUnauthorizedAsync(Map.of()).join()).isNull();
    }

    @Test
    void logoutAndLogoutAllClearTheSessionOnlyAfterSuccessfulResponses() {
        AtomicInteger call = new AtomicInteger();
        RecordingTransport transport = new RecordingTransport(request -> {
            if (request.url().getPath().endsWith("/login")) {
                return new Response(200, Map.of(), "login");
            }
            return new Response(call.incrementAndGet() == 1 ? 200 : 403, Map.of(), call.get() == 1 ? "" : "error");
        });
        LoginMatrixAuthentication authentication = authentication(transport, true, codec());
        authentication.buildAuthenticationHeaders(true);

        authentication.logout();

        assertThat(authentication.isAuthenticated()).isFalse();
        authentication.buildAuthenticationHeaders(true);
        assertThatExceptionOfType(ForbiddenMatrixException.class).isThrownBy(authentication::logoutAllDevices);
        assertThat(authentication.isAuthenticated()).isTrue();
    }

    private static LoginMatrixAuthentication authentication(RecordingTransport transport, boolean refresh,
            JsonCodec codec) {
        return new LoginMatrixAuthentication(BASE_URI, codec, transport,
                new LoginAuthenticationProvider("alice", "password", refresh));
    }

    private static JsonCodec codec() {
        return new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                if (type == LoginResponse.class && "login".equals(json)) {
                    return type.cast(INITIAL);
                }
                if (type == RefreshResponse.class && "refresh".equals(json)) {
                    return type.cast(new RefreshResponse("new-token", null, null));
                }
                if (type == ErrorBody.class && "error".equals(json)) {
                    return type.cast(new ErrorBody("M_UNKNOWN_TOKEN", "Unknown token", null));
                }
                throw new IllegalArgumentException(type.getName() + ": " + json);
            }

            @Override
            public <T> T deserialize(String json, TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return value.getClass().getSimpleName();
            }
        };
    }

    private static LoginResponse session(String accessToken, String refreshToken) {
        return new LoginResponse(accessToken, UserId.of("@alice:example.org"), refreshToken, null,
                DeviceId.of("DEVICE"), null, null);
    }

    private static final class RecordingTransport implements Transport {

        private final Function<Request, Response> response;
        private final List<Request> requests = new ArrayList<>();

        private RecordingTransport(Function<Request, Response> response) {
            this.response = response;
        }

        @Override
        public Response execute(Request request) {
            requests.add(request);
            return response.apply(request);
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return CompletableFuture.completedFuture(execute(request));
        }
    }
}
