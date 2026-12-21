package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Intermediate class of the exceptions built from an error response of the homeserver.
 *
 * <p>
 * Unlike the {@link MatrixException} base, this branch carries the HTTP status of the response, because only actual
 * homeserver error responses have one. The code is the {@code errcode} of the response when present.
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
