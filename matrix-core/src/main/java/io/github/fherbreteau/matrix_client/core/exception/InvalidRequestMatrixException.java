package io.github.fherbreteau.matrix_client.core.exception;

public class InvalidRequestMatrixException extends MatrixException {

    public InvalidRequestMatrixException(String code, String error) {
        super(400, code, error);
    }

}
