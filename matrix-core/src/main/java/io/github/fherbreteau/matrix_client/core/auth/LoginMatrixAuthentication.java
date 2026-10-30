/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package io.github.fherbreteau.matrix_client.core.auth;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.transport.HttpMethod;
import io.github.fherbreteau.matrix_client.core.transport.HttpRequest;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest.Identifier;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest.UserIdentifier;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.RefreshRequest;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;

class LoginMatrixAuthentication implements MatrixAuthentication {

    private final URI loginUri;
    private final URI refreshUri;
    private final LoginRequest login;
    private final HttpTransport transport;
    private final SessionHolder holder;

    LoginMatrixAuthentication(URI baseUri, JsonCodec codec, HttpTransport transport,
            LoginAuthenticationProvider provider) {
        loginUri = baseUri.resolve("_matrix/client/v3/login");
        refreshUri = provider.isRefresh() ? baseUri.resolve("_matrix/client/v3/refresh") : null;
        Identifier identifier = new UserIdentifier(provider.username());
        login = LoginRequest.password(identifier, provider.password(), provider.isRefresh(), null);
        this.transport = transport;
        holder = new SessionHolder(() -> login(codec), (l) -> refresh(l, codec));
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

    @Override
    public void refresh() {
        holder.refresh();
    }

    private LoginResponse login(JsonCodec codec) {
        String body = codec.serialize(login);
        HttpRequest request = new HttpRequest(HttpMethod.POST, loginUri, null, body);
        HttpResponse response = transport.execute(request);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), LoginResponse.class);
        }
        throw new MatrixException(-1, "M_UNKNOWN", "Unknown error");
    }

    private LoginResponse refresh(LoginResponse oldSession, JsonCodec codec) {
        if (refreshUri == null) {
            return null;
        }
        RefreshRequest input = new RefreshRequest(oldSession.refreshToken());
        String body = codec.serialize(input);
        HttpRequest request = new HttpRequest(HttpMethod.POST, refreshUri, null, body);
        HttpResponse response = transport.execute(request);
        if (response.isSuccess()) {
            RefreshResponse output = codec.deserialize(response.body(), RefreshResponse.class);
            return new LoginResponse(output.accessToken(), oldSession.userId(), output.refreshToken(),
                    output.expiresInMs(), oldSession.deviceId(), oldSession.homeServer(), oldSession.wellKnown());
        }
        return null;
    }
}
