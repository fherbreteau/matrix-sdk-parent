package io.github.fherbreteau.matrix_client.model.e2ee;

import static java.util.Objects.requireNonNull;

/**
 * Reason why the homeserver rejected one signature of a signature upload.
 *
 * @param errcode the Matrix error code, for example {@code M_INVALID_SIGNATURE}; never {@code null}
 * @param error   the human-readable error message, or {@code null} when absent
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keyssignaturesupload POST
 *       /_matrix/client/v3/keys/signatures/upload
 */
public record SignatureUploadFailure(String errcode, String error) {

    /**
     * Creates a signature upload failure.
     *
     * @param errcode the Matrix error code
     * @param error   the human-readable error message, or {@code null}
     * @throws NullPointerException if {@code errcode} is {@code null}
     */
    public SignatureUploadFailure {
        requireNonNull(errcode);
    }
}
