package io.github.fherbreteau.matrix_client.model.device;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;

import io.github.fherbreteau.matrix_client.model.DeviceId;

/**
 * Request body of the bulk deletion of devices of the current user. The access tokens associated with the deleted
 * devices are invalidated.
 * <p>
 * The endpoint uses the User-Interactive Authentication API, except when it is called by an application service.
 *
 * @param devices the identifiers of the devices to delete
 * @param auth    the additional authentication data of the User-Interactive Authentication API; {@code null} for the
 *                    first attempt or when no authentication is required. Changed in Matrix v1.17: not required when
 *                    the request is made by an application service.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3delete_devices POST
 *       /_matrix/client/v3/delete_devices
 * @spec https://spec.matrix.org/v1.19/client-server-api/#user-interactive-authentication-api User-Interactive
 *       Authentication API
 * @matrix.changed v1.17 User-Interactive Authentication is no longer required when the endpoint is used by an
 *                 application service.
 */
public record DeleteDevicesRequest(List<DeviceId> devices, AuthenticationData auth) {

    /**
     * Creates a bulk device deletion request.
     *
     * @param devices the identifiers of the devices to delete
     * @param auth    the additional authentication data, or {@code null}
     * @throws NullPointerException if {@code devices} is {@code null}
     */
    public DeleteDevicesRequest {
        devices = ModelValues.immutableValue(devices);

        requireNonNull(devices);
    }
}
