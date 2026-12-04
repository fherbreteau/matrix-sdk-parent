package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.DevicesResponse;
import io.github.fherbreteau.matrix_client.core.DeviceManagement;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.device.DeleteDevicesRequest;
import io.github.fherbreteau.matrix_client.model.device.Device;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse;

class DeviceManagementImplTest extends ManagementTestSupport {
    private DeviceManagementImpl management() {
        return new DeviceManagementImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void listsAndGetsDevices() {
        Device device = new Device(new DeviceId("D1"), "Phone", null, null);
        codec.values.put(DevicesResponse.class, new DevicesResponse(List.of(device)));
        codec.values.put(Device.class, device);

        DeviceManagement management = management();
        assertThat(management.listDevices()).containsExactly(device);
        assertPath("/_matrix/client/v3/devices");
        assertThat(management.getDevice(new DeviceId("D1"))).isEqualTo(device);
        assertPath("/_matrix/client/v3/devices/D1");
        assertThatThrownBy(() -> management.getDevice(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void updatesAndDeletesDevicesAndHandlesErrors() {
        DeviceManagement management = management();
        management.updateDevice(new DeviceId("D1"), "Updated");
        assertPath("/_matrix/client/v3/devices/D1");
        management.deleteDevice(new DeviceId("D1"), new AuthenticationData("m.login.password", null, Map.of()));
        assertPath("/_matrix/client/v3/devices/D1");
        management.deleteDevices(new DeleteDevicesRequest(List.of(new DeviceId("D1")), null));
        assertPath("/_matrix/client/v3/delete_devices");

        failWithForbidden();
        assertThatThrownBy(management::listDevices).isInstanceOf(ForbiddenMatrixException.class);
        codec.values.put(AuthenticationResponse.class,
                new AuthenticationResponse(null, "M_FORBIDDEN", "denied", List.of(), null, null));
        DeleteDevicesRequest request = new DeleteDevicesRequest(List.of(), null);
        assertThatThrownBy(() -> management.deleteDevices(request)).isInstanceOf(ForbiddenMatrixException.class);
    }
}
