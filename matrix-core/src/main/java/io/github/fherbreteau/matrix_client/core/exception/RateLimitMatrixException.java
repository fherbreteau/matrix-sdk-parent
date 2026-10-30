package io.github.fherbreteau.matrix_client.core.exception;

public class RateLimitMatrixException extends MatrixException {

    private final int retryAfterMs;

    public RateLimitMatrixException(String code, String error, int retryAfterMs) {
        super(429, code, error);
        this.retryAfterMs = retryAfterMs;
    }

    public int retryAfterMs() {
        return retryAfterMs;
    }

}
