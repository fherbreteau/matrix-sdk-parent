package io.github.fherbreteau.matrix_client.model.admin;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Information about the sessions and connections of a user. The homeserver may restrict this request to the user
 * themselves or to server administrators.
 *
 * @param devices the devices of the user, keyed by device ID; {@code null} if not given
 * @param userId  the user the information is about; {@code null} if not given
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3adminwhoisuserid GET
 *       /_matrix/client/v3/admin/whois/{userId}
 */
public record WhoIsResponse(Map<String, DeviceInfo> devices, UserId userId) {
    /** Creates a WhoIsResponse value. */
    public WhoIsResponse {
        devices = ModelValues.immutableValue(devices);
    }

    /**
     * Sessions of one device of the user.
     *
     * @param sessions the sessions of the device, one per login; {@code null} if not given
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3adminwhoisuserid_response-200_deviceinfo
     *       whois DeviceInfo
     */
    public record DeviceInfo(List<SessionInfo> sessions) {
        /** Creates a DeviceInfo value. */
        public DeviceInfo {
            sessions = ModelValues.immutableValue(sessions);
        }

    }

    /**
     * What the user did with the access token obtained by one login.
     *
     * @param connections the connections of the session; {@code null} if not given
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3adminwhoisuserid_response-200_sessioninfo
     *       whois SessionInfo
     */
    public record SessionInfo(List<ConnectionInfo> connections) {
        /** Creates a SessionInfo value. */
        public SessionInfo {
            connections = ModelValues.immutableValue(connections);
        }

    }

    /**
     * One connection of a session.
     *
     * @param ip        the IP address most recently seen for the session; {@code null} if not given
     * @param lastSeen  when the session was last active, as a Unix timestamp. {@code null} if not given.
     * @param userAgent the user agent last seen for the session; {@code null} if not given
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3adminwhoisuserid_response-200_connectioninfo
     *       whois ConnectionInfo
     */
    public record ConnectionInfo(String ip, Instant lastSeen, String userAgent) {
    }
}
