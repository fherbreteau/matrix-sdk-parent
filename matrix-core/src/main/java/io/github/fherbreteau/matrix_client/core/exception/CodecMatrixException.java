package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Indicates that the SDK could not serialize a request or deserialize a response.
 *
 * <p>
 * This SDK exception has no Matrix equivalent.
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
