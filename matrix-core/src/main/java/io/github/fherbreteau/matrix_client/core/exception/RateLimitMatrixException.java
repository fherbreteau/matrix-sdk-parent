package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Represents a Matrix rate-limit error response with HTTP status 429.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#rate-limiting Rate limiting
 * @spec https://spec.matrix.org/v1.19/client-server-api/#standard-error-response Standard error response
 */
@SuppressWarnings("java:S110")
public class RateLimitMatrixException extends ResponseMatrixException {

    /** Suggested server delay before retrying, in milliseconds. */
    private final long retryAfterMs;

    /**
     * Creates an exception for an HTTP 429 rate-limit response.
     *
     * @param code         the response's Matrix error code
     * @param error        the response's human-readable error description
     * @param retryAfterMs the suggested delay before retrying, in milliseconds
     */
    public RateLimitMatrixException(String code, String error, long retryAfterMs) {
        super(429, code, error);
        this.retryAfterMs = retryAfterMs;
    }

    /**
     * Returns the suggested delay before retrying after the rate-limit response.
     *
     * @return the retry delay in milliseconds; zero indicates no positive delay is known
     */
    public long retryAfterMs() {
        return retryAfterMs;
    }

}
