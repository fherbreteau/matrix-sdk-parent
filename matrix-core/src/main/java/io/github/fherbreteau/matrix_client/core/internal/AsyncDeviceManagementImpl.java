package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncDeviceManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.device.DeleteDevicesRequest;
import io.github.fherbreteau.matrix_client.model.device.Device;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link DeviceManagementImpl} without blocking. Thread-safe. */
final class AsyncDeviceManagementImpl implements AsyncDeviceManagement {

    private final DeviceManagementImpl delegate;
    private final Transport transport;

    AsyncDeviceManagementImpl(DeviceManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<List<Device>> listDevices() {
        return ApiCall.async(transport, delegate::listDevicesCall);
    }

    @Override
    public CompletableFuture<Device> getDevice(DeviceId deviceId) {
        return ApiCall.async(transport, () -> delegate.getDeviceCall(deviceId));
    }

    @Override
    public CompletableFuture<Void> updateDevice(DeviceId deviceId, String displayName) {
        return ApiCall.async(transport, () -> delegate.updateDeviceCall(deviceId, displayName));
    }

    @Override
    public CompletableFuture<Void> deleteDevice(DeviceId deviceId, AuthenticationData auth) {
        return ApiCall.async(transport, () -> delegate.deleteDeviceCall(deviceId, auth));
    }

    @Override
    public CompletableFuture<Void> deleteDevices(DeleteDevicesRequest request) {
        return ApiCall.async(transport, () -> delegate.deleteDevicesCall(request));
    }
}
