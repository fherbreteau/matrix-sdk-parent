package io.github.fherbreteau.matrix_client.model.device;

import static java.util.Objects.requireNonNull;

import java.time.Instant;

import io.github.fherbreteau.matrix_client.model.DeviceId;

/**
 * Information about a device of the current user, as returned by the device management endpoints. It is the response
 * body of the request for a single device, and the element of the {@code devices} list returned for all devices.
 *
 * @param deviceId    the identifier of the device
 * @param displayName the display name set by the user for the device; {@code null} when no name has been set
 * @param lastSeenIp  the IP address where the device was last seen, possibly a few minutes out of date; {@code null}
 *                        when unknown
 * @param lastSeenTs  the time the device was last seen, possibly a few minutes out of date; {@code null} when unknown
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3devicesdeviceid GET
 *       /_matrix/client/v3/devices/{deviceId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3devices_response-200_device Devices Device
 */
public record Device(DeviceId deviceId, String displayName, String lastSeenIp, Instant lastSeenTs) {

    /**
     * Creates the information about a device.
     *
     * @param deviceId    the identifier of the device
     * @param displayName the display name set by the user for the device, or {@code null}
     * @param lastSeenIp  the IP address where the device was last seen, or {@code null}
     * @param lastSeenTs  the time the device was last seen, or {@code null}
     * @throws NullPointerException if {@code deviceId} is {@code null}
     */
    public Device {
        requireNonNull(deviceId);
    }
}
