package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.auth.DeviceAuthorization;
import io.github.fherbreteau.matrix_client.core.auth.OAuth2Login;
import io.github.fherbreteau.matrix_client.core.auth.PendingAuthorization;
import io.github.fherbreteau.matrix_client.core.auth.RefreshOnUnauthorizedTransport;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.OAuth2AuthenticationMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnauthorizedMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.internal.model.OAuthErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.ClientRegistrationRequest;
import io.github.fherbreteau.matrix_client.model.auth.ClientRegistrationResponse;
import io.github.fherbreteau.matrix_client.model.auth.DeviceAuthorizationResponse;
import io.github.fherbreteau.matrix_client.model.auth.OAuthTokenResponse;

class OAuth2LoginImplTest {

    private static final URI BASE = URI.create("https://matrix.example");
    private static final URI REDIRECT = URI.create("http://127.0.0.1:8080/callback");
    private static final UserId ALICE = UserId.of("@alice:example.org");

    private final JsonCodecTester codec = new JsonCodecTester();
    private final Server server = new Server();
    private final TestTimer timer = new TestTimer();

    @BeforeEach
    void registerResponses() {
        codec.registerDeserialization("metadata", metadata(uri("device")));
        codec.registerDeserialization("tokens", tokens("access-1", "refresh-1"));
        codec.registerDeserialization("refreshed", tokens("access-2", "refresh-2"));
        codec.registerDeserialization("whoami", new WhoAmIResponse(DeviceId.of("DEVICE"), false, ALICE));
        codec.registerDeserialization("device",
                new DeviceAuthorizationResponse("device-code", "ABCD", uri("verify"), null, 600L, null));
        codec.registerDeserialization("unknown", new ErrorBody("M_UNKNOWN_TOKEN", "expired", null));
        for (String error : List.of("authorization_pending", "slow_down", "access_denied", "invalid_grant")) {
            codec.registerDeserialization(error, new OAuthErrorBody(error, "description"));
        }
        server.answer("auth_metadata", ok("metadata"));
        server.answer("whoami", ok("whoami"));
    }

    @Test
    void reportsAHomeserverWithoutOAuth() {
        server.answer("auth_metadata", new Response(404, Map.of(), ""));

        assertThatExceptionOfType(OAuth2AuthenticationMatrixException.class).isThrownBy(this::login);
    }

    @Test
    void registersTheClient() {
        ClientRegistrationResponse registered = new ClientRegistrationResponse("client", null, null, null, null, null,
                null, null, null, null, null, null);
        codec.registerDeserialization("registered", registered);
        codec.registerSerialization(ClientRegistrationRequest.class, "{}");
        server.answer("register", new Response(201, Map.of(), "registered"),
                new Response(400, Map.of(), "invalid_grant"), new Response(502, Map.of(), ""));
        OAuth2Login login = login();
        ClientRegistrationRequest request = new ClientRegistrationRequest(null, "app", uri("app"), null, null, null,
                null, null, null, null, null);

        assertThat(login.register(request)).isSameAs(registered);
        assertThat(server.last("register").headers()).containsEntry("Content-Type", "application/json");
        assertThatThrownBy(() -> login.register(request)).isInstanceOfSatisfying(ResponseMatrixException.class,
                failure -> assertThat(failure.getCode()).isEqualTo("invalid_grant"));
        assertThatThrownBy(() -> login.register(request)).isInstanceOfSatisfying(ResponseMatrixException.class,
                failure -> assertThat(failure.getCode()).isEqualTo("SDK_OAUTH_ERROR"));
    }

    @Test
    void buildsTheAuthorizationRequestWithPkceAndExchangesTheCode() throws Exception {
        server.answer("token", ok("tokens"));
        OAuth2Login login = login();

        PendingAuthorization pending = login.startAuthorization("client", REDIRECT);
        Map<String, String> query = parameters(pending.authorizationUri().getRawQuery());
        assertThat(query).containsEntry("response_type", "code").containsEntry("client_id", "client")
                .containsEntry("redirect_uri", REDIRECT.toString()).containsEntry("response_mode", "query")
                .containsEntry("code_challenge_method", "S256")
                .containsEntry("scope",
                        "urn:matrix:client:api:* urn:matrix:client:device:" + pending.deviceId().value())
                .doesNotContainKey("prompt");

        MatrixClient client = login.completeAuthorization(pending,
                callback("code=the%20code&state=" + query.get("state")));

        Map<String, String> form = parameters(server.last("token").body());
        assertThat(server.last("token").headers()).containsEntry("Content-Type", "application/x-www-form-urlencoded");
        assertThat(form).containsEntry("grant_type", "authorization_code").containsEntry("code", "the code")
                .containsEntry("client_id", "client").containsEntry("redirect_uri", REDIRECT.toString());
        String verifier = form.get("code_verifier");
        assertThat(verifier).matches("[A-Za-z0-9_-]{43,128}");
        assertThat(query).containsEntry("code_challenge", Base64.getUrlEncoder().withoutPadding().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII))));
        assertThat(client.userManagement()).isNotNull();
        assertThat(server.last("versions").headers()).containsEntry("Authorization", "Bearer access-1");
        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> login.startAuthorization("client", REDIRECT));
        login.close();
        assertThat(server.closed).isFalse();
        client.close();
        assertThat(server.closed).isTrue();
    }

    @Test
    void usesTheFragmentForARemoteHttpsRedirect() {
        server.answer("token", ok("tokens"));
        OAuth2Login login = login();
        URI redirect = uri("callback");

        PendingAuthorization pending = login.startAuthorization("client", redirect, DeviceId.of("DEVICE"), "create");
        Map<String, String> query = parameters(pending.authorizationUri().getRawQuery());
        assertThat(query).containsEntry("response_mode", "fragment").containsEntry("prompt", "create");
        assertThat(pending.toString()).doesNotContain(query.get("state"));

        assertThat(login.completeAuthorization(pending, URI.create(redirect + "#code=c&state=" + query.get("state"))))
                .isNotNull();
    }

    @Test
    @DisplayName("Fails without requesting a token when the state does not match or the user refused")
    void checksTheCallback() {
        OAuth2Login login = login();
        PendingAuthorization pending = login.startAuthorization("client", REDIRECT);
        String state = parameters(pending.authorizationUri().getRawQuery()).get("state");

        for (String query : List.of("code=c&state=other", "code=c")) {
            assertThatThrownBy(() -> login.completeAuthorization(pending, callback(query))).isInstanceOfSatisfying(
                    MatrixException.class,
                    failure -> assertThat(failure.getCode()).isEqualTo("SDK_OAUTH_STATE_MISMATCH"));
        }
        URI refused = callback("error=access_denied&error_description=no&state=" + state);
        assertThatThrownBy(() -> login.completeAuthorization(pending, refused)).hasMessage("no");
        URI withoutCode = callback("state=" + state);
        assertThatThrownBy(() -> login.completeAuthorization(pending, withoutCode)).isInstanceOf(MatrixException.class);
        assertThat(server.count("token")).isZero();
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> login.completeAuthorization(null, REDIRECT));
    }

    @Test
    void pollsNoFasterThanTheServerAsks() throws Exception {
        server.answer("device", ok("device"));
        server.answer("token", error("authorization_pending"), error("slow_down"), null, ok("tokens"));
        OAuth2Login login = login();
        DeviceAuthorization authorization = login.startDeviceAuthorization("client", null);

        MatrixClient client = login.completeDeviceAuthorization(authorization).get(5, TimeUnit.SECONDS);

        assertThat(client).isNotNull();
        assertThat(timer.delays).containsExactly(Duration.ofSeconds(5), Duration.ofSeconds(5), Duration.ofSeconds(10),
                Duration.ofSeconds(20));
        assertThat(parameters(server.last("token").body()))
                .containsEntry("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                .containsEntry("device_code", "device-code").containsEntry("client_id", "client");
    }

    @Test
    void stopsPollingOnDenial() {
        server.answer("device", ok("device"));
        server.answer("token", error("access_denied"));
        OAuth2Login login = login();

        CompletableFuture<MatrixClient> result = login
                .completeDeviceAuthorization(login.startDeviceAuthorization("client", null));

        assertThatThrownBy(result::join).cause().isInstanceOfSatisfying(ResponseMatrixException.class,
                failure -> assertThat(failure.getCode()).isEqualTo("access_denied"));
        assertThat(server.count("token")).isOne();
    }

    @Test
    void stopsPollingWhenTheCodeExpires() {
        server.answer("device", ok("device"));
        server.fallback("token", error("authorization_pending"));
        OAuth2Login login = login();

        CompletableFuture<MatrixClient> result = login
                .completeDeviceAuthorization(login.startDeviceAuthorization("client", null));

        assertThatThrownBy(result::join).cause().isInstanceOfSatisfying(MatrixException.class,
                failure -> assertThat(failure.getCode()).isEqualTo("expired_token"));
        assertThat(server.count("token")).isEqualTo(119);
    }

    @Test
    void stopsPollingWhenCancelled() {
        server.answer("device", ok("device"));
        timer.manual = true;
        OAuth2Login login = login();
        CompletableFuture<MatrixClient> result = login
                .completeDeviceAuthorization(login.startDeviceAuthorization("client", null));

        result.cancel(true);

        assertThat(timer.pending).isCancelled();
        assertThat(server.count("token")).isZero();
    }

    @Test
    void requiresTheDeviceEndpoint() {
        codec.registerDeserialization("metadata", metadata(null));
        OAuth2Login login = login();

        assertThatThrownBy(() -> login.startDeviceAuthorization("client", null)).isInstanceOfSatisfying(
                MatrixException.class, failure -> assertThat(failure.getCode()).isEqualTo("SDK_OAUTH_UNSUPPORTED"));
        login.close();
        assertThat(server.closed).isTrue();
    }

    @Test
    void refreshesOnceForConcurrentUnknownTokens() {
        OAuth2Authentication authentication = authentication();
        CompletableFuture<Response> refresh = new CompletableFuture<>();
        server.pending("token", refresh);
        server.answering(
                request -> request.url().getPath().endsWith("/sync")
                        ? "Bearer access-1".equals(request.headers().get("Authorization"))
                                ? new Response(401, Map.of(), "unknown")
                                : ok("done")
                        : null);
        Transport transport = RefreshOnUnauthorizedTransport.wrap(server, authentication, codec);
        Request request = new Request(Method.GET, uri("sync"), authentication.buildAuthenticationHeaders(true), null);

        List<CompletableFuture<Response>> responses = IntStream.range(0, 3)
                .mapToObj(index -> transport.executeAsync(request)).toList();
        refresh.complete(ok("refreshed"));

        assertThat(responses).hasSize(3).allSatisfy(response -> assertThat(response.join().body()).isEqualTo("done"));
        // A request refused after the refresh is only sent again
        assertThat(transport.execute(request).body()).isEqualTo("done");
        assertThat(server.count("token")).isOne();
        assertThat(parameters(server.last("token").body())).containsEntry("grant_type", "refresh_token")
                .containsEntry("refresh_token", "refresh-1").containsEntry("client_id", "client");
    }

    @Test
    void keepsTheSessionAfterAServerErrorAndEndsItAfterARefusal() {
        OAuth2Authentication authentication = authentication();
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        server.answer("token", new Response(503, Map.of(), ""), error("invalid_grant"));

        assertThatExceptionOfType(ResponseMatrixException.class)
                .isThrownBy(() -> authentication.refreshIfUnauthorized(headers));
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThatExceptionOfType(ResponseMatrixException.class)
                .isThrownBy(() -> authentication.refreshIfUnauthorized(headers));
        assertThat(authentication.isAuthenticated()).isFalse();
        assertThat(authentication.refreshIfUnauthorized(headers)).isFalse();
        assertThat(authentication.buildAuthenticationHeaders(false)).isEmpty();
        assertThatExceptionOfType(UnauthorizedMatrixException.class)
                .isThrownBy(() -> authentication.buildAuthenticationHeaders(true));
    }

    @Test
    void revokesTheTokensOnLogout() {
        OAuth2Authentication authentication = authentication();
        server.answer("revoke", new Response(503, Map.of(), ""), ok(""));

        assertThatExceptionOfType(ResponseMatrixException.class).isThrownBy(authentication::logout);
        assertThat(authentication.isAuthenticated()).isTrue();
        authentication.logout();
        authentication.logout();

        assertThat(authentication.isAuthenticated()).isFalse();
        assertThat(server.count("revoke")).isEqualTo(2);
        assertThat(parameters(server.last("revoke").body())).containsEntry("token", "refresh-1")
                .containsEntry("token_type_hint", "refresh_token");
        assertThatExceptionOfType(UnsupportedOperationException.class).isThrownBy(authentication::logoutAllDevices);
    }

    @Test
    void revokesTheTokensOfARunningRefresh() throws Exception {
        OAuth2Authentication authentication = authentication();
        CompletableFuture<Response> refresh = new CompletableFuture<>();
        server.pending("token", refresh);
        server.answer("revoke", ok(""));
        authentication.refreshIfUnauthorizedAsync(authentication.buildAuthenticationHeaders(true));

        CompletableFuture<Void> logout = CompletableFuture.runAsync(authentication::logout);
        refresh.completeOnTimeout(ok("refreshed"), 50, TimeUnit.MILLISECONDS);
        logout.get(5, TimeUnit.SECONDS);

        assertThat(parameters(server.last("revoke").body())).containsEntry("token", "refresh-2");
        assertThat(authentication.isAuthenticated()).isFalse();
    }

    @Test
    void revokesTheTokensAsynchronously() {
        OAuth2Authentication authentication = authentication();
        server.answer("revoke", new Response(503, Map.of(), ""), ok(""));

        CompletableFuture<Void> refused = authentication.logoutAsync();
        assertThatThrownBy(refused::join).cause().isInstanceOf(ResponseMatrixException.class);
        assertThat(authentication.isAuthenticated()).isTrue();
        authentication.logoutAsync().join();

        assertThat(authentication.isAuthenticated()).isFalse();
        assertThat(authentication.logoutAsync()).isCompleted();
        assertThat(server.count("revoke")).isEqualTo(2);
    }

    @Test
    void cancelsTheRevocationWithTheLogout() {
        OAuth2Authentication authentication = authentication();
        CompletableFuture<Response> revocation = new CompletableFuture<>();
        server.pending("revoke", revocation);
        CompletableFuture<Void> logout = authentication.logoutAsync();

        logout.cancel(true);

        assertThat(revocation).isCancelled();
        assertThat(authentication.isAuthenticated()).isTrue();
    }

    @Test
    void offersTheAsynchronousLogoutOfASignedInClient() throws Exception {
        server.answer("token", ok("tokens"));
        server.answer("revoke", ok(""));
        OAuth2Login login = login();
        PendingAuthorization pending = login.startAuthorization("client", REDIRECT);
        String state = parameters(pending.authorizationUri().getRawQuery()).get("state");

        try (MatrixClient client = login.completeAuthorization(pending, callback("code=c&state=" + state))) {
            CompletableFuture<Void> allDevices = client.async().logoutAllDevices();
            assertThatThrownBy(allDevices::join).cause().isInstanceOf(UnsupportedOperationException.class);
            client.async().logout().join();
        }

        assertThat(server.count("revoke")).isOne();
    }

    private OAuth2Login login() {
        return OAuth2LoginImpl.create(BASE, false, codec, server, true, timer);
    }

    private OAuth2Authentication authentication() {
        return new OAuth2Authentication(server, codec, metadata(uri("device")), "client", ALICE,
                tokens("access-1", "refresh-1"));
    }

    private static AuthMetadataResponse metadata(URI deviceEndpoint) {
        return new AuthMetadataResponse(null, null, uri("authorize"), List.of("S256"), deviceEndpoint,
                List.of("authorization_code", "refresh_token"), uri(""), null, uri("register"),
                List.of("query", "fragment"), List.of("code"), uri("revoke"), uri("token"));
    }

    private static OAuthTokenResponse tokens(String access, String refresh) {
        return new OAuthTokenResponse(access, "Bearer", 300L, refresh, null);
    }

    private static URI uri(String path) {
        return URI.create("https://auth.example/" + path);
    }

    private static URI callback(String query) {
        return URI.create(REDIRECT + "?" + query);
    }

    private static Response ok(String body) {
        return new Response(200, Map.of(), body);
    }

    private static Response error(String code) {
        return new Response(400, Map.of(), code);
    }

    private static Map<String, String> parameters(String encoded) {
        Map<String, String> parameters = new HashMap<>();
        for (String part : encoded.split("&")) {
            String[] pair = part.split("=", 2);
            parameters.put(pair[0], URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
        }
        return parameters;
    }

    /** Answers by the last segment of the path; a {@code null} answer is a communication failure. */
    private static final class Server implements Transport {

        private final Map<String, Deque<Response>> answers = new HashMap<>();
        private final Map<String, Response> fallbacks = new HashMap<>();
        private final Map<String, CompletableFuture<Response>> pending = new HashMap<>();
        private final List<Request> requests = new CopyOnWriteArrayList<>();
        private Function<Request, Response> answering = request -> null;
        private boolean closed;

        void answer(String endpoint, Response... responses) {
            Deque<Response> queue = new ArrayDeque<>();
            for (Response response : responses) {
                queue.add(response == null ? new Response(0, Map.of(), null) : response);
            }
            answers.put(endpoint, queue);
        }

        void fallback(String endpoint, Response response) {
            fallbacks.put(endpoint, response);
        }

        void pending(String endpoint, CompletableFuture<Response> response) {
            pending.put(endpoint, response);
        }

        void answering(Function<Request, Response> function) {
            answering = function;
        }

        long count(String endpoint) {
            return requests.stream().filter(request -> request.url().getPath().endsWith("/" + endpoint)).count();
        }

        Request last(String endpoint) {
            return requests.stream().filter(request -> request.url().getPath().endsWith("/" + endpoint))
                    .reduce((first, second) -> second).orElseThrow();
        }

        @Override
        public Response execute(Request request) {
            return executeAsync(request).join();
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            requests.add(request);
            String path = request.url().getPath();
            String endpoint = path.substring(path.lastIndexOf('/') + 1);
            if (pending.containsKey(endpoint)) {
                return pending.get(endpoint);
            }
            Response response = answering.apply(request);
            if (response == null) {
                Deque<Response> queue = answers.get(endpoint);
                response = queue == null || queue.isEmpty() ? fallbacks.get(endpoint) : queue.poll();
            }
            if (response == null && "versions".equals(endpoint)) {
                response = ok(JsonCodecTester.SUPPORTED_VERSIONS);
            }
            if (response == null) {
                response = new Response(404, Map.of(), "");
            }
            if (response.statusCode() == 0) {
                return CompletableFuture.failedFuture(new TransportMatrixException("unreachable", null));
            }
            return CompletableFuture.completedFuture(response);
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    private static final class TestTimer implements OAuth2LoginImpl.Timer {

        private final List<Duration> delays = new ArrayList<>();
        private Instant now = Instant.EPOCH;
        private boolean manual;
        private CompletableFuture<Void> pending;

        @Override
        public Instant now() {
            return now;
        }

        @Override
        public CompletableFuture<Void> delay(Duration delay) {
            delays.add(delay);
            now = now.plus(delay);
            pending = manual ? new CompletableFuture<>() : CompletableFuture.completedFuture(null);
            return pending;
        }
    }
}
