package io.github.fherbreteau.matrix_client.model.auth;

/**
 * Tokens issued by the OAuth 2.0 token endpoint. {@link #toString()} does not show the tokens.
 *
 * @param accessToken  the access token
 * @param tokenType    the type of the access token, such as {@code Bearer}
 * @param expiresIn    the lifetime of the access token, in seconds
 * @param refreshToken the refresh token
 * @param scope        the granted scope, space separated
 * @spec https://spec.matrix.org/v1.19/client-server-api/#login-flows Login flows
 * @spec https://spec.matrix.org/v1.19/client-server-api/#refresh-token-grant Refresh token grant
 * @matrix.added v1.15
 */
public record OAuthTokenResponse(String accessToken, String tokenType, Long expiresIn, String refreshToken,
        String scope) {

    @Override
    public String toString() {
        return "OAuthTokenResponse[tokenType=" + tokenType + ", expiresIn=" + expiresIn + ", scope=" + scope + "]";
    }

}
