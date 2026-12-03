package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Represents a standard Matrix error response with its HTTP status code.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#standard-error-response Standard error response
 */
public class ResponseMatrixException extends MatrixException {

    /** HTTP status associated with the error response. */
    private final int httpStatus;

    /**
     * Creates an exception for an HTTP error response.
     *
     * @param httpStatus the HTTP status code returned by the homeserver
     * @param code       the response's Matrix error code
     * @param error      the response's human-readable error description
     */
    public ResponseMatrixException(int httpStatus, String code, String error) {
        super(code, error);
        this.httpStatus = httpStatus;
    }

    /**
     * Returns the HTTP status code carried by this response error.
     *
     * @return the HTTP status code
     */
    public int httpStatus() {
        return httpStatus;
    }
}
