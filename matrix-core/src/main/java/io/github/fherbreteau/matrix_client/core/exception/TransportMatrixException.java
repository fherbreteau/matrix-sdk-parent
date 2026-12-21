package io.github.fherbreteau.matrix_client.core.exception;

import java.io.IOException;

/**
 * Indicates that a communication failure (connection, timeout, I/O, interruption) prevented the SDK from completing
 * HTTP communication with the homeserver.
 *
 * <p>
 * Thrown by {@code Transport} implementations only when no HTTP response was received; HTTP error responses are
 * returned to the caller and mapped by matrix-core. Uses the SDK-specific {@code SDK_TRANSPORT} code and carries no
 * HTTP status.
 */
public class TransportMatrixException extends MatrixException {

    /**
     * Creates an exception for an HTTP transport failure.
     *
     * @param error a description of the communication failure
     * @param e     the underlying I/O failure; retained as the cause
     */
    public TransportMatrixException(String error, IOException e) {
        super("SDK_TRANSPORT", error, e);
    }
}
