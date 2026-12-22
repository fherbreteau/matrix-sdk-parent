package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Indicates that the SDK could not serialize a request or deserialize a response (blocking failure only).
 *
 * <p>
 * Serialization failures use the {@code M_BAD_JSON} Matrix code; response parsing failures use the SDK-specific
 * {@code SDK_BAD_RESPONSE} code. The original failure is preserved as the cause, and the message never includes the
 * payload content. This exception carries no HTTP status: it is not a homeserver response.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#common-error-codes Common error codes
 */
public class CodecMatrixException extends MatrixException {

    private CodecMatrixException(String code, String error) {
        super(code, error);
    }

    private CodecMatrixException(String code, String error, Throwable cause) {
        super(code, error, cause);
    }

    /**
     * Creates an exception for a request serialization failure, using the {@code M_BAD_JSON} code.
     *
     * @param error the serialization failure description; may be {@code null}
     * @return an exception identifying the serialization failure
     */
    public static CodecMatrixException serializationException(String error) {
        return new CodecMatrixException("M_BAD_JSON", error);
    }

    /**
     * Creates an exception for a request serialization failure with its underlying cause.
     *
     * @param error the serialization failure description; may be {@code null}
     * @param cause the underlying failure; may be {@code null}
     * @return an exception identifying the serialization failure
     */
    public static CodecMatrixException serializationException(String error, Throwable cause) {
        return new CodecMatrixException("M_BAD_JSON", error, cause);
    }

    /**
     * Creates an exception for a response deserialization failure, using the {@code SDK_BAD_RESPONSE} code.
     *
     * @param error the deserialization failure description; may be {@code null}
     * @return an exception identifying the deserialization failure
     */
    public static CodecMatrixException deserializationException(String error) {
        return new CodecMatrixException("SDK_BAD_RESPONSE", error);
    }

    /**
     * Creates an exception for a response deserialization failure with its underlying cause.
     *
     * @param error the deserialization failure description; may be {@code null}
     * @param cause the underlying failure; may be {@code null}
     * @return an exception identifying the deserialization failure
     */
    public static CodecMatrixException deserializationException(String error, Throwable cause) {
        return new CodecMatrixException("SDK_BAD_RESPONSE", error, cause);
    }
}
