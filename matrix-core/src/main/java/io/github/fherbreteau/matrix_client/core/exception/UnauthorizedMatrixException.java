package io.github.fherbreteau.matrix_client.core.exception;

public class UnauthorizedMatrixException extends MatrixException {

    public UnauthorizedMatrixException() {
        super(401, "M_UNAUTHORIZED", "Authentication is required");
    }
}