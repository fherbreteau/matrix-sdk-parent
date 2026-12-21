package io.github.fherbreteau.matrix_client.core.exception;

/**
 * Indicates that the requested room operation requires the room to be upgraded to a specified room version.
 *
 * <p>
 * This SDK exception has no Matrix equivalent; it is produced locally before the request is sent, uses the SDK-specific
 * {@code SDK_ROOM_UPGRADE_REQUIRED} code, and carries no HTTP status.
 */
public class RoomUpgradeRequiredMatrixException extends MatrixException {

    /**
     * Creates the exception with the room version required by the requested operation.
     *
     * @param expectedVersion the room version to which the room must be upgraded; concatenated into the exception
     *                            message
     */
    public RoomUpgradeRequiredMatrixException(String expectedVersion) {
        super("SDK_ROOM_UPGRADE_REQUIRED", "Upgrade room to version " + expectedVersion);
    }
}
