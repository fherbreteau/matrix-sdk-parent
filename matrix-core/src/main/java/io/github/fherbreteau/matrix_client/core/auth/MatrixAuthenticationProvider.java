package io.github.fherbreteau.matrix_client.core.auth;

import java.net.URI;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;

public interface MatrixAuthenticationProvider {

    public MatrixAuthentication create(URI baseUri, JsonCodec codec, HttpTransport transport);

    public static MatrixAuthenticationProvider withUsernamePassword(String username, String password, boolean refresh) {
        return new LoginAuthenticationProvider(username, password, refresh);
    }

    public static MatrixAuthenticationProvider withFixedToken(String accessToken) {
        return new FixedTokenAuthenticationProvider(accessToken);
    }
}