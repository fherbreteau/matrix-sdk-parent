package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.device.Device;

/**
 * Response body of the list of the devices of the user.
 *
 * @param devices the devices of the user
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3devices GET /_matrix/client/v3/devices
 */
public record DevicesResponse(List<Device> devices) {
}
