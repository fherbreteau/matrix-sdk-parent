package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Represents a Matrix error response with HTTP status 404, indicating that the requested resource was not found.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#standard-error-response Standard error response
 */
@SuppressWarnings("java:S110")
public class NotFoundMatrixException extends ResponseMatrixException {

    /**
     * Creates an exception for an HTTP 404 response.
     *
     * @param errorCode the response's Matrix error code
     * @param message   the response's human-readable error description
     */
    public NotFoundMatrixException(String errorCode, String message) {
        super(404, errorCode, message);
    }
}
