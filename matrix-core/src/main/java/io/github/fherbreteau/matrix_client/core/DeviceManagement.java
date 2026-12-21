package io.github.fherbreteau.matrix_client.core;

import java.util.List;

import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.device.DeleteDevicesRequest;
import io.github.fherbreteau.matrix_client.model.device.Device;

/**
 * Manages devices registered to the authenticated user's account.
 *
 * <p>
 * Operations require an access token. Device deletion uses user-interactive authentication when required by the
 * homeserver; an {@link AdditionalAuthenticationRequiredMatrixException} exposes the next authentication challenge.
 * Homeserver and transport failures are reported as {@link MatrixException}; rate-limited responses use
 * {@link RateLimitMatrixException}.
 */
public interface DeviceManagement {

    /**
     * Lists devices registered to the authenticated user.
     *
     * @return the user's registered devices
     * @throws MatrixException if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3devices GET /_matrix/client/v3/devices
     */
    List<Device> listDevices();

    /**
     * Retrieves metadata for one device belonging to the authenticated user.
     *
     * @param deviceId identifier of the device to retrieve
     * @return the device metadata
     * @throws NullPointerException if {@code deviceId} is {@code null}
     * @throws MatrixException      if the device is unknown or the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3devicesdeviceid GET
     *       /_matrix/client/v3/devices/{deviceId}
     */
    Device getDevice(DeviceId deviceId);

    /**
     * Updates the display name of a registered device.
     *
     * @param deviceId    identifier of the device to update
     * @param displayName new display name; {@code null} leaves the current name unchanged
     * @throws NullPointerException if {@code deviceId} is {@code null}
     * @throws MatrixException      if the device is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @matrix.changed v1.17 Application services can create devices with this endpoint.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3devicesdeviceid PUT
     *       /_matrix/client/v3/devices/{deviceId}
     */
    void updateDevice(DeviceId deviceId, String displayName);

    /**
     * Deletes a device without supplying additional user-interactive authentication data.
     *
     * @param deviceId identifier of the device to delete
     * @throws NullPointerException                            if {@code deviceId} is {@code null}
     * @throws AdditionalAuthenticationRequiredMatrixException if the homeserver requires user-interactive
     *                                                             authentication
     * @throws MatrixException                                 if the homeserver rejects the authenticated request,
     *                                                             including for rate limiting
     * @matrix.changed v1.17 Application services do not need user-interactive authentication.
     * @matrix.changed v1.18 OAuth 2.0-aware clients must use account-management actions instead when supported.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3devicesdeviceid DELETE
     *       /_matrix/client/v3/devices/{deviceId}
     */
    default void deleteDevice(DeviceId deviceId) {
        deleteDevice(deviceId, null);
    }

    /**
     * Deletes a device, optionally supplying user-interactive authentication data.
     *
     * @param deviceId identifier of the device to delete
     * @param auth     additional user-interactive authentication data, or {@code null} to begin or continue
     *                     authentication without new data
     * @throws NullPointerException                            if {@code deviceId} is {@code null}
     * @throws AdditionalAuthenticationRequiredMatrixException if the supplied authentication is insufficient
     * @throws MatrixException                                 if the homeserver rejects the authenticated request,
     *                                                             including for rate limiting
     * @matrix.changed v1.17 Application services do not need user-interactive authentication.
     * @matrix.changed v1.18 OAuth 2.0-aware clients must use account-management actions instead when supported.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3devicesdeviceid DELETE
     *       /_matrix/client/v3/devices/{deviceId}
     */
    void deleteDevice(DeviceId deviceId, AuthenticationData auth);

    /**
     * Deletes multiple devices, optionally using user-interactive authentication data in the request.
     *
     * @param request device identifiers and optional user-interactive authentication data
     * @throws NullPointerException                            if {@code request} is {@code null}
     * @throws AdditionalAuthenticationRequiredMatrixException if the homeserver requires further user-interactive
     *                                                             authentication
     * @throws MatrixException                                 if the homeserver rejects the authenticated request,
     *                                                             including for rate limiting
     * @matrix.changed v1.17 Application services do not need user-interactive authentication.
     * @matrix.changed v1.18 OAuth 2.0-aware clients must use account-management actions instead when supported.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3delete_devices POST
     *       /_matrix/client/v3/delete_devices
     */
    void deleteDevices(DeleteDevicesRequest request);
}
