package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Indicates that the homeserver advertises a Matrix specification version below the SDK's minimum supported version.
 *
 * <p>
 * This SDK exception has no Matrix equivalent; it is produced locally based on server-version discovery.
 */
public class UnsupportedServerMatrixException extends MatrixException {

    /**
     * Creates the exception for a homeserver specification version below v1.10.
     *
     * @param version the version advertised by the homeserver and included in the exception message
     */
    public UnsupportedServerMatrixException(String version) {
        super("SDK_UNSUPPORTED_SERVER", "Server Specification version is < 1.10 : " + version);
    }
}
