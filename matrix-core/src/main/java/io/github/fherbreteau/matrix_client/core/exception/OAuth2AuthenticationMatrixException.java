package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Indicates that the homeserver does not support the Matrix OAuth 2.0 Authentication API.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#oauth-20-api OAuth 2.0 API
 * @spec https://spec.matrix.org/v1.19/client-server-api/#standard-error-response Standard error response
 */
@SuppressWarnings("java:S110")
public class OAuth2AuthenticationMatrixException extends NotFoundMatrixException {

    /**
     * Creates the exception with the {@code M_UNRECOGNIZED} error code and a fixed unsupported-API message.
     */
    public OAuth2AuthenticationMatrixException() {
        super("M_UNRECOGNIZED", "OAuth 2 Authentication API not supported");
    }
}
