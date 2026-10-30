package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Request body of the update of a device.
 *
 * @param displayName the new display name of the device; {@code null} to leave it unchanged
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3devicesdeviceid PUT
 *       /_matrix/client/v3/devices/{deviceId}
 */
public record UpdateDeviceRequest(String displayName) {
}
