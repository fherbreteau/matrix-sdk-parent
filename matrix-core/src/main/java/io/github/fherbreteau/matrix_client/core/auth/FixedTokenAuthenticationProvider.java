package io.github.fherbreteau.matrix_client.core.auth;

import java.net.URI;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;

/**
 * FixedTokenAuthenticationProvider
 */
class FixedTokenAuthenticationProvider implements MatrixAuthenticationProvider {

    private final String userId;
    private final String accessToken;

    FixedTokenAuthenticationProvider(String userId, String accessToken) {
        this.accessToken = accessToken;
        this.userId = userId;
    }

    @Override
    public MatrixAuthentication create(URI baseUri, JsonCodec codec, HttpTransport transport) {
        return new FixedTokenMatrixAuthentication(userId, accessToken);
    }

}
