/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package io.github.fherbreteau.matrix_client.core.auth;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest.Identifier;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest.UserIdentifier;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.core.internal.ErrorHandler;
import io.github.fherbreteau.matrix_client.core.internal.model.RefreshRequest;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;
import java.util.concurrent.CompletableFuture;

class LoginMatrixAuthentication implements MatrixAuthentication, Refreshable, Disconnectable {

    private final URI loginUri;
    private final URI refreshUri;
    private final URI logoutUri;
    private final URI logoutAllUri;
    private final LoginRequest login;
    private final JsonCodec codec;
    private final Transport transport;
    private final SessionHolder holder;
    private final ErrorHandler handler;
    private volatile LoginResponse previousSession;

    LoginMatrixAuthentication(URI baseUri, JsonCodec codec, Transport transport, LoginAuthenticationProvider provider) {
        loginUri = resolveEndpoint(baseUri, "_matrix/client/v3/login");
        refreshUri = provider.isRefresh() ? resolveEndpoint(baseUri, "_matrix/client/v3/refresh") : null;
        logoutUri = resolveEndpoint(baseUri, "_matrix/client/v3/logout");
        logoutAllUri = resolveEndpoint(baseUri, "_matrix/client/v3/logout/all");
        Identifier identifier = new UserIdentifier(provider.username());
        login = LoginRequest.password(identifier, provider.password(), provider.isRefresh(), null);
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

    boolean refreshIfUnauthorized(Map<String, String> headers) {
        LoginResponse session = matchingSession(headers);
        if (session == null || refreshUri == null) {
            return false;
        }
        holder.refreshIfCurrent(session);
        return true;
    }

    CompletableFuture<LoginResponse> refreshIfUnauthorizedAsync(Map<String, String> headers) {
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
        Request request = new Request(Method.POST, loginUri, null, body);
        Response response = transport.execute(request);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), LoginResponse.class);
        }
        throw handler.handleException(response);
    }

    private java.util.concurrent.CompletableFuture<LoginResponse> refreshAsync(LoginResponse oldSession) {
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
