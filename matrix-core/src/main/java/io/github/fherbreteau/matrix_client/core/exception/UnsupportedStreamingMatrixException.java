package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Indicates that a streaming operation was called on a client whose transport does not support streaming.
 *
 * <p>
 * This SDK exception has no Matrix equivalent; it is produced locally, nothing is sent, it uses the SDK-specific
 * {@code SDK_STREAMING_UNSUPPORTED} code, and carries no HTTP status.
 */
public class UnsupportedStreamingMatrixException extends MatrixException {

    private static final String CODE = "SDK_STREAMING_UNSUPPORTED";

    /**
     * Creates the exception.
     */
    public UnsupportedStreamingMatrixException() {
        super(CODE, "The transport does not support streaming");
    }
}
