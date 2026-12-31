package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

import io.github.fherbreteau.matrix_client.core.auth.Disconnectable;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.UnauthorizedMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.OAuthTokenResponse;

/**
 * OAuth 2.0 tokens of one session, refreshed with the refresh token grant and revoked on logout. Tokens are never
 * logged.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#refresh-token-grant Refresh token grant
 * @spec https://spec.matrix.org/v1.19/client-server-api/#token-revocation Token revocation
 */
final class OAuth2Authentication implements RenewableAuthentication, Disconnectable {

    private static final String AUTHORIZATION = "Authorization";
    private static final String BEARER = "Bearer ";

    private final Transport transport;
    private final JsonCodec codec;
    private final URI tokenEndpoint;
    private final URI revocationEndpoint;
    private final String clientId;
    private final UserId userId;

    // Guarded by this; the access token is also read without the lock.
    private volatile String accessToken;
    private String refreshToken;
    private CompletableFuture<Boolean> renewal;
    private boolean loggingOut;

    OAuth2Authentication(Transport transport, JsonCodec codec, AuthMetadataResponse metadata, String clientId,
            UserId userId, OAuthTokenResponse tokens) {
        this.transport = transport;
        this.codec = codec;
        this.tokenEndpoint = metadata.tokenEndpoint();
        this.revocationEndpoint = metadata.revocationEndpoint();
        this.clientId = clientId;
        this.userId = userId;
        this.accessToken = tokens.accessToken();
        this.refreshToken = tokens.refreshToken();
    }

    @Override
    public boolean isAuthenticated() {
        return accessToken != null;
    }

    @Override
    public Map<String, String> buildAuthenticationHeaders(boolean required) {
        String token = accessToken;
        if (token != null) {
            return Map.of(AUTHORIZATION, BEARER + token);
        }
        if (required) {
            throw new UnauthorizedMatrixException("M_UNKNOWN_TOKEN", "The OAuth 2.0 session has ended, sign in again");
        }
        return Map.of();
    }

    @Override
    public UserId userId() {
        return userId;
    }

    @Override
    public boolean refreshIfUnauthorized(Map<String, String> headers) {
        CompletableFuture<Boolean> renewed = renew(headers, request -> {
            try {
                return CompletableFuture.completedFuture(transport.execute(request));
            } catch (RuntimeException failure) {
                return CompletableFuture.failedFuture(failure);
            }
        });
        try {
            return renewed.join();
        } catch (CompletionException failure) {
            if (failure.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw failure;
        }
    }

    @Override
    public CompletableFuture<Boolean> refreshIfUnauthorizedAsync(Map<String, String> headers) {
        return renew(headers, transport::executeAsync);
    }

    private CompletableFuture<Boolean> renew(Map<String, String> headers,
            Function<Request, CompletableFuture<Response>> send) {
        String authorization = headers == null ? null : headers.get(AUTHORIZATION);
        CompletableFuture<Boolean> result;
        Map<String, String> parameters = new LinkedHashMap<>();
        synchronized (this) {
            if (authorization == null || accessToken == null) {
                return CompletableFuture.completedFuture(false);
            }
            if (!authorization.equals(BEARER + accessToken)) {
                // Already refreshed since the request was sent
                return CompletableFuture.completedFuture(true);
            }
            if (renewal != null) {
                return renewal;
            }
            if (loggingOut || refreshToken == null) {
                return CompletableFuture.completedFuture(false);
            }
            parameters.put(OAuthRequests.GRANT_TYPE, OAuthRequests.REFRESH_TOKEN);
            parameters.put(OAuthRequests.REFRESH_TOKEN, refreshToken);
            parameters.put(OAuthRequests.CLIENT_ID, clientId);
            result = new CompletableFuture<>();
            renewal = result;
        }
        CompletableFuture<Response> sent;
        try {
            sent = send.apply(OAuthRequests.form(tokenEndpoint, parameters));
        } catch (RuntimeException failure) {
            sent = CompletableFuture.failedFuture(failure);
        }
        sent.whenComplete((response, failure) -> renewed(result, response, failure));
        return result;
    }

    // A network failure or a server error keeps the refresh token; a refusal ends the session.
    private void renewed(CompletableFuture<Boolean> result, Response response, Throwable failure) {
        Throwable error = failure;
        synchronized (this) {
            renewal = null;
            if (error == null) {
                try {
                    apply(response);
                } catch (RuntimeException refused) {
                    error = refused;
                }
            }
        }
        if (error == null) {
            result.complete(true);
        } else {
            result.completeExceptionally(error);
        }
    }

    private void apply(Response response) {
        if (response.isSuccess()) {
            OAuthTokenResponse tokens = OAuthRequests.tokens(codec, response);
            accessToken = tokens.accessToken();
            if (tokens.refreshToken() != null) {
                refreshToken = tokens.refreshToken();
            }
            return;
        }
        int status = response.statusCode();
        if (status >= 400 && status < 500 && status != 429) {
            accessToken = null;
            refreshToken = null;
        }
        throw OAuthRequests.failure(codec, response);
    }

    @Override
    public void logout() {
        CompletableFuture<Boolean> pending = startLogout();
        try {
            if (pending != null) {
                // Revoke the tokens issued by the running refresh, whatever its outcome
                pending.handle((renewed, failure) -> null).join();
            }
            ApiCall<Void> revocation = revocation();
            if (revocation != null) {
                revocation.execute(transport);
            }
        } finally {
            endLogout();
        }
    }

    /** Same as {@link #logout()} without blocking; cancelling the future cancels the revocation. */
    CompletableFuture<Void> logoutAsync() {
        CompletableFuture<Boolean> pending = startLogout();
        // The refresh is shared with other requests: cancelling the logout must not cancel it.
        CompletableFuture<Object> refreshed = pending == null ? CompletableFuture.completedFuture(null)
                : pending.handle((renewed, failure) -> null);
        CompletableFuture<Void> result = Futures.unwrap(Futures.compose(refreshed, done -> {
            ApiCall<Void> revocation = revocation();
            return revocation == null ? CompletableFuture.completedFuture(null) : revocation.send(transport);
        }));
        result.whenComplete((done, failure) -> endLogout());
        return result;
    }

    private synchronized CompletableFuture<Boolean> startLogout() {
        loggingOut = true;
        return renewal;
    }

    private synchronized void endLogout() {
        loggingOut = false;
    }

    // Null when the session has already ended
    private ApiCall<Void> revocation() {
        Map<String, String> parameters = new LinkedHashMap<>();
        synchronized (this) {
            String token = refreshToken != null ? refreshToken : accessToken;
            if (token == null) {
                return null;
            }
            parameters.put("token", token);
            parameters.put("token_type_hint", refreshToken != null ? OAuthRequests.REFRESH_TOKEN : "access_token");
            parameters.put(OAuthRequests.CLIENT_ID, clientId);
        }
        return new ApiCall<>(OAuthRequests.form(revocationEndpoint, parameters), response -> {
            if (!response.isSuccess()) {
                throw OAuthRequests.failure(codec, response);
            }
            synchronized (this) {
                accessToken = null;
                refreshToken = null;
            }
            return null;
        });
    }

    @Override
    public void logoutAllDevices() {
        throw new UnsupportedOperationException(
                "A client signed in with OAuth 2.0 cannot use the legacy logout endpoints");
    }
}
