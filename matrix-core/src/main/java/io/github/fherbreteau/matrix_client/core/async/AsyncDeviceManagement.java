package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.DeviceManagement;
import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.device.DeleteDevicesRequest;
import io.github.fherbreteau.matrix_client.model.device.Device;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link DeviceManagement}. Every operation returns without waiting for the network and gives the
 * result of the blocking form. The exceptions documented as thrown complete the returned future instead, and cancelling
 * a future cancels the request in flight.
 */
public interface AsyncDeviceManagement {

    /**
     * Lists devices registered to the authenticated user.
     *
     * @return a future completed with the user's registered devices
     * @throws MatrixException if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3devices GET /_matrix/client/v3/devices
     */
    CompletableFuture<List<Device>> listDevices();

    /**
     * Retrieves metadata for one device belonging to the authenticated user.
     *
     * @param deviceId identifier of the device to retrieve
     * @return a future completed with the device metadata
     * @throws NullPointerException if {@code deviceId} is {@code null}
     * @throws MatrixException      if the device is unknown or the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3devicesdeviceid GET
     *       /_matrix/client/v3/devices/{deviceId}
     */
    CompletableFuture<Device> getDevice(DeviceId deviceId);

    /**
     * Updates the display name of a registered device.
     *
     * @param deviceId    identifier of the device to update
     * @param displayName new display name; {@code null} leaves the current name unchanged
     * @return a future completed once the operation is done
     * @throws NullPointerException if {@code deviceId} is {@code null}
     * @throws MatrixException      if the device is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @matrix.changed v1.17 Application services can create devices with this endpoint.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3devicesdeviceid PUT
     *       /_matrix/client/v3/devices/{deviceId}
     */
    CompletableFuture<Void> updateDevice(DeviceId deviceId, String displayName);

    /**
     * Deletes a device without supplying additional user-interactive authentication data.
     *
     * @param deviceId identifier of the device to delete
     * @return a future completed once the operation is done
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
    default CompletableFuture<Void> deleteDevice(DeviceId deviceId) {
        return deleteDevice(deviceId, null);
    }

    /**
     * Deletes a device, optionally supplying user-interactive authentication data.
     *
     * @param deviceId identifier of the device to delete
     * @param auth     additional user-interactive authentication data, or {@code null} to begin or continue
     *                     authentication without new data
     * @return a future completed once the operation is done
     * @throws NullPointerException                            if {@code deviceId} is {@code null}
     * @throws AdditionalAuthenticationRequiredMatrixException if the supplied authentication is insufficient
     * @throws MatrixException                                 if the homeserver rejects the authenticated request,
     *                                                             including for rate limiting
     * @matrix.changed v1.17 Application services do not need user-interactive authentication.
     * @matrix.changed v1.18 OAuth 2.0-aware clients must use account-management actions instead when supported.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3devicesdeviceid DELETE
     *       /_matrix/client/v3/devices/{deviceId}
     */
    CompletableFuture<Void> deleteDevice(DeviceId deviceId, AuthenticationData auth);

    /**
     * Deletes multiple devices, optionally using user-interactive authentication data in the request.
     *
     * @param request device identifiers and optional user-interactive authentication data
     * @return a future completed once the operation is done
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
    CompletableFuture<Void> deleteDevices(DeleteDevicesRequest request);
}
