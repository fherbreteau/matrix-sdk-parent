package io.github.fherbreteau.matrix_client.core.internal;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.auth.DeviceAuthorization;
import io.github.fherbreteau.matrix_client.core.auth.OAuth2Login;
import io.github.fherbreteau.matrix_client.core.auth.PendingAuthorization;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.OAuth2AuthenticationMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.OAuthErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.ClientRegistrationRequest;
import io.github.fherbreteau.matrix_client.model.auth.ClientRegistrationResponse;
import io.github.fherbreteau.matrix_client.model.auth.DeviceAuthorizationResponse;
import io.github.fherbreteau.matrix_client.model.auth.OAuthTokenResponse;

/** OAuth 2.0 sign-in of one client. */
public final class OAuth2LoginImpl implements OAuth2Login {

    private static final String API_SCOPE = "urn:matrix:client:api:*";
    private static final String DEVICE_SCOPE = "urn:matrix:client:device:";
    private static final String DEVICE_CODE_GRANT = "urn:ietf:params:oauth:grant-type:device_code";
    private static final Duration DEFAULT_INTERVAL = Duration.ofSeconds(5);
    private static final Duration SLOW_DOWN_STEP = Duration.ofSeconds(5);

    /** Time source of the device grant, replaced by the tests. */
    interface Timer {

        Instant now();

        CompletableFuture<Void> delay(Duration delay);
    }

    private static final Timer SYSTEM_TIMER = new Timer() {
        @Override
        public Instant now() {
            return Instant.now();
        }

        @Override
        public CompletableFuture<Void> delay(Duration delay) {
            return CompletableFuture.runAsync(() -> {
            }, CompletableFuture.delayedExecutor(delay.toMillis(), TimeUnit.MILLISECONDS));
        }
    };

    private final MatrixContext context;
    private final Transport transport;
    private final JsonCodec codec;
    private final AuthMetadataResponse metadata;
    private final boolean ownsTransport;
    private final Timer timer;
    private final SecureRandom random = new SecureRandom();
    private final AtomicBoolean signedIn = new AtomicBoolean();

    private OAuth2LoginImpl(MatrixContext context, AuthMetadataResponse metadata, boolean ownsTransport, Timer timer) {
        this.context = context;
        this.transport = context.transport();
        this.codec = context.codec();
        this.metadata = metadata;
        this.ownsTransport = ownsTransport;
        this.timer = timer;
    }

    /** Runs discovery when asked to, reads the server versions and then the server metadata. */
    public static OAuth2Login create(URI baseUri, boolean discover, JsonCodec codec, Transport transport,
            boolean ownsTransport) {
        return create(baseUri, discover, codec, transport, ownsTransport, SYSTEM_TIMER);
    }

    static OAuth2Login create(URI baseUri, boolean discover, JsonCodec codec, Transport transport,
            boolean ownsTransport, Timer timer) {
        MatrixContext context = MatrixContext.create(baseUri, discover, codec, transport);
        URI uri = UriBuilder.fromBase(context.baseUri()).path("/_matrix/client/v1/auth_metadata").build();
        Response response = transport.get(uri, null);
        if (response.isNotFound()) {
            throw new OAuth2AuthenticationMatrixException();
        }
        if (!response.isSuccess()) {
            throw new ErrorHandler(codec).handleException(response);
        }
        AuthMetadataResponse metadata = codec.deserialize(response.body(), AuthMetadataResponse.class);
        return new OAuth2LoginImpl(context, metadata, ownsTransport, timer);
    }

    @Override
    public AuthMetadataResponse metadata() {
        return metadata;
    }

    @Override
    public ClientRegistrationResponse register(ClientRegistrationRequest request) {
        requireNonNull(request, "request");
        checkNotSignedIn();
        URI endpoint = endpoint(metadata.registrationEndpoint(), "registration");
        Response response = transport.execute(new Request(Method.POST, endpoint,
                Map.of("Content-Type", "application/json"), codec.serialize(request)));
        if (!response.isSuccess()) {
            throw OAuthRequests.failure(codec, response);
        }
        return codec.deserialize(response.body(), ClientRegistrationResponse.class);
    }

    @Override
    public PendingAuthorization startAuthorization(String clientId, URI redirectUri, DeviceId deviceId, String prompt) {
        requireNonNull(clientId, "clientId");
        requireNonNull(redirectUri, "redirectUri");
        checkNotSignedIn();
        URI endpoint = endpoint(metadata.authorizationEndpoint(), "authorization");
        DeviceId device = deviceId != null ? deviceId : newDeviceId();
        String state = randomString(32);
        String verifier = randomString(32);
        // Fragments are required for the https redirect URIs of a remote host
        boolean fragment = "https".equalsIgnoreCase(redirectUri.getScheme()) && !isLoopback(redirectUri.getHost());
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("response_type", "code");
        parameters.put(OAuthRequests.CLIENT_ID, clientId);
        parameters.put("redirect_uri", redirectUri.toString());
        parameters.put("scope", scope(device));
        parameters.put("state", state);
        parameters.put("response_mode", fragment ? "fragment" : "query");
        parameters.put("code_challenge", challenge(verifier));
        parameters.put("code_challenge_method", "S256");
        if (prompt != null) {
            parameters.put("prompt", prompt);
        }
        String separator = endpoint.getRawQuery() == null ? "?" : "&";
        URI address = URI.create(endpoint + separator + OAuthRequests.encode(parameters));
        return new Pending(address, device, clientId, redirectUri, state, verifier, fragment);
    }

    @Override
    public MatrixClient completeAuthorization(PendingAuthorization authorization, URI callback) {
        if (!(authorization instanceof Pending pending)) {
            throw new IllegalArgumentException("The authorization was not started by this API");
        }
        requireNonNull(callback, "callback");
        checkNotSignedIn();
        Map<String, String> answer = parameters(
                pending.fragment() ? callback.getRawFragment() : callback.getRawQuery());
        String state = answer.get("state");
        if (state == null || !MessageDigest.isEqual(state.getBytes(StandardCharsets.UTF_8),
                pending.state().getBytes(StandardCharsets.UTF_8))) {
            throw new MatrixException("SDK_OAUTH_STATE_MISMATCH",
                    "The callback does not answer this authorization request");
        }
        if (answer.containsKey("error")) {
            throw new MatrixException(answer.get("error"), answer.get("error_description"));
        }
        String code = answer.get("code");
        if (code == null) {
            throw new MatrixException(OAuthRequests.ERROR, "The callback has no authorization code");
        }
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put(OAuthRequests.GRANT_TYPE, "authorization_code");
        parameters.put("code", code);
        parameters.put("redirect_uri", pending.redirectUri().toString());
        parameters.put(OAuthRequests.CLIENT_ID, pending.clientId());
        parameters.put("code_verifier", pending.verifier());
        Response response = transport.execute(OAuthRequests.form(tokenEndpoint(), parameters));
        if (!response.isSuccess()) {
            throw OAuthRequests.failure(codec, response);
        }
        MatrixClient client = client(pending.clientId(), OAuthRequests.tokens(codec, response));
        if (!signedIn.compareAndSet(false, true)) {
            throw alreadySignedIn();
        }
        return client;
    }

    @Override
    public DeviceAuthorization startDeviceAuthorization(String clientId, DeviceId deviceId) {
        requireNonNull(clientId, "clientId");
        checkNotSignedIn();
        URI endpoint = endpoint(metadata.deviceAuthorizationEndpoint(), "device authorization");
        tokenEndpoint();
        DeviceId device = deviceId != null ? deviceId : newDeviceId();
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put(OAuthRequests.CLIENT_ID, clientId);
        parameters.put("scope", scope(device));
        Instant requested = timer.now();
        Response response = transport.execute(OAuthRequests.form(endpoint, parameters));
        if (!response.isSuccess()) {
            throw OAuthRequests.failure(codec, response);
        }
        DeviceAuthorizationResponse answer = codec.deserialize(response.body(), DeviceAuthorizationResponse.class);
        if (answer == null || answer.deviceCode() == null) {
            throw new MatrixException(OAuthRequests.ERROR, "The server returned no device code");
        }
        Instant expiry = answer.expiresIn() == null ? Instant.MAX : requested.plusSeconds(answer.expiresIn());
        return new DevicePending(answer, device, clientId, expiry);
    }

    @Override
    public CompletableFuture<MatrixClient> completeDeviceAuthorization(DeviceAuthorization authorization) {
        if (!(authorization instanceof DevicePending pending)) {
            throw new IllegalArgumentException("The authorization was not started by this API");
        }
        checkNotSignedIn();
        Long interval = pending.response().interval();
        Polling polling = new Polling(pending);
        polling.schedule(interval == null || interval <= 0 ? DEFAULT_INTERVAL : Duration.ofSeconds(interval));
        return polling.result;
    }

    @Override
    public void close() {
        if (ownsTransport && signedIn.compareAndSet(false, true)) {
            transport.close();
        }
    }

    /** One run of the device grant: at most one delay or request is pending at any time. */
    private final class Polling {

        private final DevicePending pending;
        private final CompletableFuture<MatrixClient> result = new CompletableFuture<>();
        private final AtomicReference<CompletableFuture<?>> step = new AtomicReference<>();

        private Polling(DevicePending pending) {
            this.pending = pending;
            result.whenComplete((client, failure) -> {
                CompletableFuture<?> current = step.get();
                if (result.isCancelled() && current != null) {
                    current.cancel(true);
                }
            });
        }

        private void schedule(Duration interval) {
            await(timer.delay(interval), (done, failure) -> poll(interval));
        }

        private <T> void await(CompletableFuture<T> future, BiConsumer<T, Throwable> next) {
            step.set(future);
            if (result.isCancelled()) {
                future.cancel(true);
                return;
            }
            future.whenComplete((value, failure) -> {
                if (result.isDone()) {
                    return;
                }
                try {
                    next.accept(value, failure);
                } catch (RuntimeException unexpected) {
                    result.completeExceptionally(unexpected);
                }
            });
        }

        private void poll(Duration interval) {
            if (!timer.now().isBefore(pending.expiry())) {
                result.completeExceptionally(new MatrixException("expired_token", "The device code has expired"));
                return;
            }
            Map<String, String> parameters = new LinkedHashMap<>();
            parameters.put(OAuthRequests.GRANT_TYPE, DEVICE_CODE_GRANT);
            parameters.put("device_code", pending.response().deviceCode());
            parameters.put(OAuthRequests.CLIENT_ID, pending.clientId());
            await(transport.executeAsync(OAuthRequests.form(tokenEndpoint(), parameters)),
                    (response, failure) -> answered(interval, response, failure));
        }

        private void answered(Duration interval, Response response, Throwable failure) {
            if (failure != null) {
                Throwable cause = failure instanceof CompletionException ? failure.getCause() : failure;
                if (cause instanceof TransportMatrixException) {
                    schedule(interval.multipliedBy(2));
                } else if (!(cause instanceof CancellationException)) {
                    result.completeExceptionally(cause);
                }
                return;
            }
            if (response.isSuccess()) {
                signIn(OAuthRequests.tokens(codec, response));
                return;
            }
            if (response.statusCode() >= 500) {
                schedule(interval.multipliedBy(2));
                return;
            }
            OAuthErrorBody error = OAuthRequests.errorBody(codec, response);
            String code = error == null ? null : error.error();
            if (response.statusCode() == 429 || "slow_down".equals(code)) {
                schedule(interval.plus(SLOW_DOWN_STEP));
            } else if ("authorization_pending".equals(code)) {
                schedule(interval);
            } else {
                result.completeExceptionally(OAuthRequests.failure(codec, response));
            }
        }

        // Reading the user and the server versions blocks: not on the thread of the transport.
        private void signIn(OAuthTokenResponse tokens) {
            await(CompletableFuture.supplyAsync(() -> client(pending.clientId(), tokens)), (client, failure) -> {
                if (failure != null) {
                    result.completeExceptionally(failure instanceof CompletionException ? failure.getCause() : failure);
                } else if (!signedIn.compareAndSet(false, true)) {
                    result.completeExceptionally(alreadySignedIn());
                } else if (!result.complete(client)) {
                    signedIn.set(false);
                }
            });
        }
    }

    private MatrixClient client(String clientId, OAuthTokenResponse tokens) {
        String accessToken = tokens.accessToken();
        ApplicationServiceAuthentication bearer = new ApplicationServiceAuthentication(accessToken, () -> null);
        UserId userId = requireNonNull(
                new UserDataManagementImpl(context.baseUri(), transport, codec, bearer).whoAmI().userId(),
                "whoami returned no user ID");
        context.compatibility().refresh(accessToken);
        return MatrixClientImpl.signedIn(context,
                new OAuth2Authentication(transport, codec, metadata, clientId, userId, tokens), ownsTransport);
    }

    private void checkNotSignedIn() {
        if (signedIn.get()) {
            throw alreadySignedIn();
        }
    }

    private static IllegalStateException alreadySignedIn() {
        return new IllegalStateException("This sign-in has already produced a client or was closed");
    }

    // Checked before signing in, so that no session is opened that could not be refreshed and revoked
    private URI tokenEndpoint() {
        endpoint(metadata.revocationEndpoint(), "revocation");
        return endpoint(metadata.tokenEndpoint(), "token");
    }

    private static URI endpoint(URI endpoint, String name) {
        if (endpoint == null) {
            throw new MatrixException("SDK_OAUTH_UNSUPPORTED", "The authorization server has no " + name + " endpoint");
        }
        return endpoint;
    }

    private static String scope(DeviceId deviceId) {
        return API_SCOPE + " " + DEVICE_SCOPE + deviceId.value();
    }

    private DeviceId newDeviceId() {
        return DeviceId.of(randomString(12));
    }

    // URL-safe Base64 only uses characters allowed in verifiers, states and device IDs
    private String randomString(int bytes) {
        byte[] value = new byte[bytes];
        random.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private static String challenge(String verifier) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException("SHA-256 is required by every Java platform", missing);
        }
    }

    private static boolean isLoopback(String host) {
        return host != null && List.of("localhost", "127.0.0.1", "[::1]").contains(host);
    }

    private static Map<String, String> parameters(String raw) {
        Map<String, String> parameters = new HashMap<>();
        if (raw == null) {
            return parameters;
        }
        for (String part : raw.split("&")) {
            int equals = part.indexOf('=');
            if (equals > 0) {
                parameters.put(URLDecoder.decode(part.substring(0, equals), StandardCharsets.UTF_8),
                        URLDecoder.decode(part.substring(equals + 1), StandardCharsets.UTF_8));
            }
        }
        return parameters;
    }

    private record Pending(URI authorizationUri, DeviceId deviceId, String clientId, URI redirectUri, String state,
            String verifier, boolean fragment) implements PendingAuthorization {

        @Override
        public String toString() {
            return "PendingAuthorization[deviceId=" + deviceId + ", clientId=" + clientId + "]";
        }
    }

    private record DevicePending(DeviceAuthorizationResponse response, DeviceId deviceId, String clientId,
            Instant expiry) implements DeviceAuthorization {
    }
}
