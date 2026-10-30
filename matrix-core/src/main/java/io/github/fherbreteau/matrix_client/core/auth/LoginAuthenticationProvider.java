package io.github.fherbreteau.matrix_client.core.auth;

import java.net.URI;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;

class LoginAuthenticationProvider implements MatrixAuthenticationProvider {

    private final String username;

    private final String password;

    private final boolean refresh;

    LoginAuthenticationProvider(String username, String password, boolean refresh) {
        this.username = username;
        this.password = password;
        this.refresh = refresh;
    }

    @Override
    public MatrixAuthentication create(URI baseUri, JsonCodec codec, HttpTransport transport) {
        return new LoginMatrixAuthentication(baseUri, codec, transport, this);
    }

    String username() {
        return username;
    }

    String password() {
        return password;
    }

    boolean isRefresh() {
        return refresh;
    }
}