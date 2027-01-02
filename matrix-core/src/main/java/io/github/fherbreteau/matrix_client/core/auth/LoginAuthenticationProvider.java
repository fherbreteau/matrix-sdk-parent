package io.github.fherbreteau.matrix_client.core.auth;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.LoginMatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;

class LoginAuthenticationProvider implements MatrixAuthenticationProvider {

    private final LoginRequest request;

    LoginAuthenticationProvider(String username, String password, boolean refresh) {
        this(LoginRequest.password(new LoginRequest.UserIdentifier(username), password, refresh, null));
    }

    LoginAuthenticationProvider(LoginRequest request) {
        this.request = request;
    }

    @Override
    public MatrixAuthentication create(URI baseUri, JsonCodec codec, Transport transport) {
        return new LoginMatrixAuthentication(baseUri, codec, transport, request, Map.of());
    }

}
