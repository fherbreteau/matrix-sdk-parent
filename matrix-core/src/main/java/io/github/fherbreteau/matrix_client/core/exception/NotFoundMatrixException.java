package io.github.fherbreteau.matrix_client.core.exception;

public class NotFoundMatrixException extends MatrixException {

    public NotFoundMatrixException(String errorCode, String message) {
        super(404, errorCode, message);
    }

    public NotFoundMatrixException(String errorCode, String message, Throwable cause) {
        super(404, errorCode, message, cause);
    }
}