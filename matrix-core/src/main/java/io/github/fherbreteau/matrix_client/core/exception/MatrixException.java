package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Common base of every exception thrown by the SDK.
 *
 * <p>
 * The code is the Matrix {@code errcode} when one applies, or an SDK-specific code starting with {@code SDK_} when no
 * Matrix code fits. The message is the associated human-readable error description. This base deliberately carries no
 * HTTP status: only exceptions representing an actual homeserver error response expose one, through
 * {@link ResponseMatrixException}.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#standard-error-response Standard error response
 */
public class MatrixException extends RuntimeException {

    /** Matrix errcode, or an SDK-specific error code when no Matrix code applies. */
    private final String code;

    /**
     * Creates an exception with an error code and message.
     *
     * @param code  the Matrix error code or SDK-specific code; may be {@code null}
     * @param error the human-readable error description; may be {@code null}
     */
    public MatrixException(String code, String error) {
        super(error);
        this.code = code;
    }

    /**
     * Creates an exception with an error code, message, and cause.
     *
     * @param code  the Matrix error code or SDK-specific code; may be {@code null}
     * @param error the human-readable error description; may be {@code null}
     * @param cause the underlying cause; may be {@code null}
     */
    public MatrixException(String code, String error, Throwable cause) {
        super(error, cause);
        this.code = code;
    }

    /**
     * Returns the Matrix error code or SDK-specific code associated with this exception.
     *
     * @return the error code, or {@code null} if none was supplied
     */
    public String getCode() {
        return code;
    }

    /**
     * Returns the human-readable error description associated with this exception.
     *
     * @return the error description, or {@code null} if none was supplied
     */
    public String getError() {
        return getMessage();
    }
}