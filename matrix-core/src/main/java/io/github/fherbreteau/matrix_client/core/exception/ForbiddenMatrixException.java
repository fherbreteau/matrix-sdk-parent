package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Represents a Matrix error response with HTTP status 403, commonly indicating forbidden access.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#standard-error-response Standard error response
 */
@SuppressWarnings("java:S110")
public class ForbiddenMatrixException extends ResponseMatrixException {

    /**
     * Creates an exception for an HTTP 403 response.
     *
     * @param code  the response's Matrix error code
     * @param error the response's human-readable error description
     */
    public ForbiddenMatrixException(String code, String error) {
        super(403, code, error);
    }
}
