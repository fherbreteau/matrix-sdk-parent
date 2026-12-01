package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.DeviceManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.AuthBody;
import io.github.fherbreteau.matrix_client.core.internal.model.DevicesResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.UpdateDeviceRequest;
import io.github.fherbreteau.matrix_client.core.transport.HttpMethod;
import io.github.fherbreteau.matrix_client.core.transport.HttpRequest;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.device.DeleteDevicesRequest;
import io.github.fherbreteau.matrix_client.model.device.Device;

public class DeviceManagementImpl implements DeviceManagement {

    private static final String DEVICES_BY_ID_URI = "/_matrix/client/v3/devices/{deviceId}";
    private final URI baseUri;
    private final HttpTransport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public DeviceManagementImpl(URI baseUri, HttpTransport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = Objects.requireNonNull(baseUri);
        this.transport = Objects.requireNonNull(transport);
        this.codec = Objects.requireNonNull(codec);
        this.authentication = Objects.requireNonNull(authentication);
        handler = new ErrorHandler(codec);
    }

    @Override
    public List<Device> listDevices() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/devices").build();
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        HttpResponse response = transport.get(uri, headers);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), DevicesResponse.class).devices();
        }
        throw handler.handleException(response);
    }

    @Override
    public Device getDevice(DeviceId deviceId) {
        URI uri = UriBuilder.fromBase(baseUri).path(DEVICES_BY_ID_URI, Objects.requireNonNull(deviceId)).build();
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        HttpResponse response = transport.get(uri, headers);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), Device.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public void updateDevice(DeviceId deviceId, String displayName) {
        URI uri = UriBuilder.fromBase(baseUri).path(DEVICES_BY_ID_URI, Objects.requireNonNull(deviceId)).build();
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(new UpdateDeviceRequest(displayName));
        HttpResponse response = transport.put(uri, headers, body);
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public void deleteDevice(DeviceId deviceId, AuthenticationData auth) {
        URI uri = UriBuilder.fromBase(baseUri).path(DEVICES_BY_ID_URI, Objects.requireNonNull(deviceId)).build();
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(new AuthBody(auth));
        HttpResponse response = transport.execute(new HttpRequest(HttpMethod.DELETE, uri, headers, body));
        if (!response.isSuccess()) {
            throw handler.handleUIAException(response);
        }
    }

    @Override
    public void deleteDevices(DeleteDevicesRequest request) {
        Objects.requireNonNull(request);
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/delete_devices").build();
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(request);
        HttpResponse response = transport.post(uri, headers, body);
        if (!response.isSuccess()) {
            throw handler.handleUIAException(response);
        }
    }
}
