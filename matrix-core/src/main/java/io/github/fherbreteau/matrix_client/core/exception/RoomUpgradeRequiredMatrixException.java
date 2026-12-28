package io.github.fherbreteau.matrix_client.core.exception;

import java.util.List;
import java.util.stream.IntStream;

import io.github.fherbreteau.matrix_client.model.RoomId;

/**
 * Indicates that the requested room operation requires the room to be upgraded to a more recent room version.
 *
 * <p>
 * This SDK exception has no Matrix equivalent; it is produced locally, the refused request is not sent, it uses the
 * SDK-specific {@code SDK_ROOM_UPGRADE_REQUIRED} code, and carries no HTTP status.
 *
 * @spec https://spec.matrix.org/v1.19/rooms/#feature-matrix Room version feature matrix
 */
public class RoomUpgradeRequiredMatrixException extends MatrixException {

    private static final String CODE = "SDK_ROOM_UPGRADE_REQUIRED";

    /** Room ID, or {@code null} when the room does not exist yet. */
    private final String roomId;
    /** Version of the room that does not support the feature. */
    private final String roomVersion;
    /** Refused feature. */
    private final Feature feature;

    /**
     * Creates the exception with the room version required by the requested operation, without further context.
     *
     * @param expectedVersion the room version to which the room must be upgraded; concatenated into the exception
     *                            message
     */
    public RoomUpgradeRequiredMatrixException(String expectedVersion) {
        super(CODE, "Upgrade room to version " + expectedVersion);
        this.roomId = null;
        this.roomVersion = null;
        this.feature = null;
    }

    /**
     * Creates the exception for a feature that the version of a room does not support.
     *
     * @param roomId      the room, or {@code null} when it does not exist yet
     * @param roomVersion the version of the room
     * @param feature     the refused feature
     */
    public RoomUpgradeRequiredMatrixException(RoomId roomId, String roomVersion, Feature feature) {
        super(CODE, "Room version " + roomVersion + " does not support " + feature + ", upgrade room to version "
                + feature.minimumRoomVersion() + " or later");
        this.roomId = roomId == null ? null : roomId.value();
        this.roomVersion = roomVersion;
        this.feature = feature;
    }

    /**
     * Returns the room concerned.
     *
     * @return the room ID, or {@code null} when the room does not exist yet or the context is unknown
     */
    public RoomId roomId() {
        return roomId == null ? null : RoomId.of(roomId);
    }

    /**
     * Returns the version of the room that does not support the feature.
     *
     * @return the room version, or {@code null} when the context is unknown
     */
    public String roomVersion() {
        return roomVersion;
    }

    /**
     * Returns the refused feature.
     *
     * @return the feature, or {@code null} when the context is unknown
     */
    public Feature feature() {
        return feature;
    }

    /**
     * A feature that only exists from some room version on.
     *
     * @spec https://spec.matrix.org/v1.19/rooms/#feature-matrix Room version feature matrix
     */
    public enum Feature {
        /** Knocking, and the {@code knock} join rule. */
        KNOCKING(7),
        /** The {@code restricted} join rule. */
        RESTRICTED_JOIN_RULE(8),
        /** The {@code knock_restricted} join rule. */
        KNOCK_RESTRICTED_JOIN_RULE(10),
        /** Additional room creators ({@code additional_creators}). */
        ADDITIONAL_CREATORS(12);

        private static final int LATEST_KNOWN_VERSION = 12;

        private final int minimumVersion;

        Feature(int minimumVersion) {
            this.minimumVersion = minimumVersion;
        }

        /**
         * Returns the first room version that supports the feature.
         *
         * @return the room version identifier
         */
        public String minimumRoomVersion() {
            return Integer.toString(minimumVersion);
        }

        /**
         * Returns the room versions known to this SDK that support the feature.
         *
         * @return the room version identifiers, oldest first
         */
        public List<String> supportedRoomVersions() {
            return IntStream.rangeClosed(minimumVersion, LATEST_KNOWN_VERSION).mapToObj(Integer::toString).toList();
        }

        /**
         * Tells whether a room version is known not to support the feature. A version unknown to this SDK is not.
         *
         * @param roomVersion the room version identifier
         * @return {@code true} if the SDK knows that the version does not support the feature
         */
        public boolean isUnsupportedBy(String roomVersion) {
            return IntStream.range(1, minimumVersion).mapToObj(Integer::toString).anyMatch(v -> v.equals(roomVersion));
        }
    }
}
