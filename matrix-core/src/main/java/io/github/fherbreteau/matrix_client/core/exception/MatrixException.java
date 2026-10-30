package io.github.fherbreteau.matrix_client.core.exception;

public class MatrixException extends RuntimeException {

    private final int httpStatus;

    private final String code;

    public MatrixException(int httpStatus, String code, String error) {
        super(error);
        this.httpStatus = httpStatus;
        this.code = code;
    }

    public MatrixException(int httpStatus, String code, String error, Throwable cause) {
        super(error, cause);
        this.httpStatus = httpStatus;
        this.code = code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getCode() {
        return code;
    }

    public String getError() {
        return getMessage();
    }
}