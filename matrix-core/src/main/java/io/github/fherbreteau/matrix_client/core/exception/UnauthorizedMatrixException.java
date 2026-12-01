package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Represents a Matrix error response with HTTP status 401, indicating an authentication failure or requirement.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#standard-error-response Standard error response
 */
@SuppressWarnings("java:S110")
public class UnauthorizedMatrixException extends ResponseMatrixException {

    /**
     * Creates an exception for an HTTP 401 response.
     *
     * @param code    the response's Matrix error code
     * @param message the response's human-readable error description
     */
    public UnauthorizedMatrixException(String code, String message) {
        super(401, code, message);
    }
}
