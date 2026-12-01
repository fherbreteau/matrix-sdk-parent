package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Indicates that the homeserver does not support the legacy Authentication API.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#legacy-api Legacy API
 * @spec https://spec.matrix.org/v1.19/client-server-api/#standard-error-response Standard error response
 */
@SuppressWarnings("java:S110")
public class LegacyAuthenticationMatrixException extends NotFoundMatrixException {

    /**
     * Creates the exception with the {@code M_UNRECOGNIZED} error code and a fixed unsupported-API message.
     */
    public LegacyAuthenticationMatrixException() {
        super("M_UNRECOGNIZED", "Legacy Authentication API not supported");
    }
}
