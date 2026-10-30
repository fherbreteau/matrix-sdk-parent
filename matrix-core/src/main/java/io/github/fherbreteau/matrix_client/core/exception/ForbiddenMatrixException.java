package io.github.fherbreteau.matrix_client.core.exception;

public class ForbiddenMatrixException extends MatrixException {

    public ForbiddenMatrixException(String error) {
        super(403, "M_FORBIDDEN", error);
    }
}
