package io.github.fherbreteau.matrix_client.core.exception;

import java.io.IOException;

/**
 * Indicates that an I/O failure prevented the SDK from completing HTTP communication with the homeserver.
 *
 * <p>
 * This SDK exception has no Matrix equivalent because no Matrix error response was received.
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
