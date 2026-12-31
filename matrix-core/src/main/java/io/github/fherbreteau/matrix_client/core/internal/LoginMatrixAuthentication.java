package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest.UserIdentifier;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.core.auth.Disconnectable;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.auth.Refreshable;
import io.github.fherbreteau.matrix_client.core.internal.model.RefreshRequest;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;
import java.util.concurrent.CompletableFuture;

/**
 * Authentication by {@code POST /login}: the password of a user, or the {@code as_token} of an application service. The
 * session is opened on first use, opened again on first use after a logout, and refreshed when it asked for a refresh
 * token.
 */
public final class LoginMatrixAuthentication implements MatrixAuthentication, Refreshable, Disconnectable {

    private final URI loginUri;
    private final URI refreshUri;
    private final URI logoutUri;
    private final URI logoutAllUri;
    private final LoginRequest login;
    private final Map<String, String> loginHeaders;
    private final JsonCodec codec;
    private final Transport transport;
    private final SessionHolder holder;
    private final ErrorHandler handler;
    private volatile LoginResponse previousSession;

    /** Password login of a user. */
    public LoginMatrixAuthentication(URI baseUri, JsonCodec codec, Transport transport, String username,
            String password, boolean refresh) {
        this(baseUri, codec, transport, LoginRequest.password(new UserIdentifier(username), password, refresh, null),
                Map.of());
    }

    LoginMatrixAuthentication(URI baseUri, JsonCodec codec, Transport transport, LoginRequest login,
            Map<String, String> loginHeaders) {
        loginUri = resolveEndpoint(baseUri, "_matrix/client/v3/login");
        refreshUri = Boolean.TRUE.equals(login.refreshToken()) ? resolveEndpoint(baseUri, "_matrix/client/v3/refresh")
                : null;
        logoutUri = resolveEndpoint(baseUri, "_matrix/client/v3/logout");
        logoutAllUri = resolveEndpoint(baseUri, "_matrix/client/v3/logout/all");
        this.login = login;
        this.loginHeaders = loginHeaders;
        this.codec = codec;
        this.transport = transport;
        holder = new SessionHolder(() -> login(codec), l -> refresh(l, codec));
        handler = new ErrorHandler(codec);
    }

    @Override
    public boolean isAuthenticated() {
        return holder.isAuthenticated();
    }

    @Override
    public Map<String, String> buildAuthenticationHeaders(boolean required) {
        if (required && !holder.isAuthenticated()) {
            holder.authenticate();
        }
        return holder.buildAuthenticationHeaders();
    }

    public boolean refreshIfUnauthorized(Map<String, String> headers) {
        LoginResponse session = matchingSession(headers);
        if (session == null || refreshUri == null) {
            return false;
        }
        holder.refreshIfCurrent(session);
        return true;
    }

    public CompletableFuture<LoginResponse> refreshIfUnauthorizedAsync(Map<String, String> headers) {
        LoginResponse session = matchingSession(headers);
        if (session == null || refreshUri == null) {
            return CompletableFuture.completedFuture(null);
        }
        return holder.refreshIfCurrentAsync(session, this::refreshAsync);
    }

    private LoginResponse matchingSession(Map<String, String> headers) {
        String authorization = headers == null ? null : headers.get("Authorization");
        LoginResponse session = holder.currentSession();
        if (authorization == null || refreshUri == null) {
            return null;
        }
        String accessToken = authorization.startsWith("Bearer ") ? authorization.substring(7) : null;
        // A server may issue no refresh token: the refusal of the access token is then the error to report.
        if (session != null && session.refreshToken() == null) {
            return null;
        }
        if (session != null && authorization.equals("Bearer " + session.accessToken())) {
            return session;
        }
        LoginResponse oldSession = previousSession;
        if (oldSession != null && accessToken != null && accessToken.equals(oldSession.accessToken())) {
            return oldSession;
        }
        return null;
    }

    @Override
    public UserId userId() {
        return holder.userId();
    }

    @Override
    public void refresh() {
        holder.refresh();
    }

    private static URI resolveEndpoint(URI baseUri, String path) {
        String base = baseUri.toString().replaceAll("/+$", "");
        return URI.create(base + "/" + path);
    }

    private LoginResponse login(JsonCodec codec) {
        String body = codec.serialize(login);
        Request request = new Request(Method.POST, loginUri, loginHeaders, body);
        Response response = transport.execute(request);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), LoginResponse.class);
        }
        throw handler.handleException(response);
    }

    private CompletableFuture<LoginResponse> refreshAsync(LoginResponse oldSession) {
        RefreshRequest input = new RefreshRequest(oldSession.refreshToken());
        String body = codec.serialize(input);
        Request request = new Request(Method.POST, refreshUri, null, body);
        return transport.executeAsync(request).thenApply(response -> {
            if (response.isSuccess()) {
                RefreshResponse output = codec.deserialize(response.body(), RefreshResponse.class);
                LoginResponse refreshedSession = new LoginResponse(output.accessToken(), oldSession.userId(),
                        output.refreshToken() == null ? oldSession.refreshToken() : output.refreshToken(),
                        output.expiresInMs(), oldSession.deviceId(), oldSession.homeServer(), oldSession.wellKnown());
                previousSession = oldSession;
                return refreshedSession;
            }
            throw handler.handleException(response);
        });
    }

    private LoginResponse refresh(LoginResponse oldSession, JsonCodec codec) {
        if (refreshUri == null) {
            return null;
        }
        RefreshRequest input = new RefreshRequest(oldSession.refreshToken());
        String body = codec.serialize(input);
        Request request = new Request(Method.POST, refreshUri, null, body);
        Response response = transport.execute(request);
        if (response.isSuccess()) {
            RefreshResponse output = codec.deserialize(response.body(), RefreshResponse.class);
            LoginResponse refreshedSession = new LoginResponse(output.accessToken(), oldSession.userId(),
                    output.refreshToken() == null ? oldSession.refreshToken() : output.refreshToken(),
                    output.expiresInMs(), oldSession.deviceId(), oldSession.homeServer(), oldSession.wellKnown());
            previousSession = oldSession;
            return refreshedSession;
        }
        throw handler.handleException(response);
    }

    @Override
    public void logout() {
        Response response = transport.post(logoutUri, buildAuthenticationHeaders(true), "");
        if (response.isSuccess()) {
            holder.clear();
            return;
        }
        throw handler.handleException(response);
    }

    @Override
    public void logoutAllDevices() {
        Response response = transport.post(logoutAllUri, buildAuthenticationHeaders(true), "");
        if (response.isSuccess()) {
            holder.clear();
            return;
        }
        throw handler.handleException(response);
    }
}
