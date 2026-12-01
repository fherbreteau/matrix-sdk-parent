package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Represents a Matrix error response with HTTP status 400, indicating that the request was rejected as invalid.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#standard-error-response Standard error response
 */
@SuppressWarnings("java:S110")
public class InvalidRequestMatrixException extends ResponseMatrixException {

    /**
     * Creates an exception for an HTTP 400 response.
     *
     * @param code  the response's Matrix error code
     * @param error the response's human-readable error description
     */
    public InvalidRequestMatrixException(String code, String error) {
        super(400, code, error);
    }

}
