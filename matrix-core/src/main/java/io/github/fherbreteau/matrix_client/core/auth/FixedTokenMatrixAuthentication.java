package io.github.fherbreteau.matrix_client.core.auth;

import java.util.Map;

class FixedTokenMatrixAuthentication implements MatrixAuthentication {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_TOKEN = "Bearer %s";

    private final String accessToken;

    FixedTokenMatrixAuthentication(String accessToken) {
        this.accessToken = accessToken;
    }

    @Override
    public boolean isAuthenticated() {
        return true;
    }

    @Override
    public Map<String, String> buildAuthenticationHeaders(boolean required) {
        return Map.of(AUTHORIZATION_HEADER, String.format(BEARER_TOKEN, accessToken));

    }

    @Override
    public void refresh() {
    }
}
