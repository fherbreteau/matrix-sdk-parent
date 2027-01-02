package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.InteractiveAuthentication;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse.FlowInformation;
import io.github.fherbreteau.matrix_client.model.device.DeleteDevicesRequest;
import io.github.fherbreteau.matrix_client.model.device.Device;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** The devices of a user, whose deletion needs user-interactive authentication. */
@BaselineMatrix
class DeviceSynapseIntegrationTest {

    private static final String PASSWORD = "m.login.password";

    @Test
    void listsAndRenamesDevices(Homeserver server) {
        TestUser user = server.register();
        DeviceId own = user.client().userDataManagement().whoAmI().deviceId();

        user.client().deviceManagement().updateDevice(own, "Test device");

        assertThat(user.client().deviceManagement().listDevices()).extracting(Device::deviceId).containsExactly(own);
        assertThat(user.client().deviceManagement().getDevice(own).displayName()).isEqualTo("Test device");
    }

    @Test
    void deletesADeviceThroughTheAuthenticationFlow(Homeserver server) {
        TestUser user = server.register();
        MatrixClient client = user.client();
        client.userDataManagement().whoAmI();
        DeviceId other = anotherDevice(server, user);

        InteractiveAuthentication<Void> flow = InteractiveAuthentication.startAction(client,
                auth -> client.deviceManagement().deleteDevice(other, auth));

        assertThat(flow.isComplete()).isFalse();
        assertThat(flow.flows()).extracting(FlowInformation::stages).anyMatch(stages -> stages.contains(PASSWORD));
        assertThat(flow.submit(PASSWORD, passwordProperties(user, "wrong password"))).isFalse();
        assertThat(flow.errorCode()).isEqualTo("M_FORBIDDEN");
        assertThat(flow.submit(PASSWORD, passwordProperties(user, user.password()))).isTrue();
        assertThat(client.deviceManagement().listDevices()).extracting(Device::deviceId).doesNotContain(other);
    }

    @Test
    void servesTheFallbackPageOfAStage(Homeserver server) {
        TestUser user = server.register();
        user.client().userDataManagement().whoAmI();
        DeviceId other = anotherDevice(server, user);
        InteractiveAuthentication<Void> flow = InteractiveAuthentication.startAction(user.client(),
                auth -> user.client().deviceManagement().deleteDevice(other, auth));

        // Synapse has no page for the password stage, but has one for the registration token stage.
        try (Transport transport = server.recording(new JdkHttpTransport())) {
            Response page = transport.get(flow.fallbackUri("m.login.registration_token"), Map.of());

            assertThat(page.statusCode()).isEqualTo(200);
            assertThat(page.body()).contains(flow.session());
        }
    }

    @Test
    void deletesSeveralDevices(Homeserver server) {
        TestUser user = server.register();
        user.client().userDataManagement().whoAmI();
        List<DeviceId> others = List.of(anotherDevice(server, user), anotherDevice(server, user));

        AdditionalAuthenticationRequiredMatrixException challenge = catchThrowableOfType(
                AdditionalAuthenticationRequiredMatrixException.class,
                () -> user.client().deviceManagement().deleteDevices(new DeleteDevicesRequest(others, null)));
        user.client().deviceManagement()
                .deleteDevices(new DeleteDevicesRequest(others, password(user, challenge.session())));

        assertThat(user.client().deviceManagement().listDevices()).extracting(Device::deviceId)
                .doesNotContainAnyElementsOf(others);
    }

    private static DeviceId anotherDevice(Homeserver server, TestUser user) {
        MatrixClient client = server.client(user.localpart(), user.password());
        return client.userDataManagement().whoAmI().deviceId();
    }

    private static AuthenticationData password(TestUser user, String session) {
        return new AuthenticationData(PASSWORD, session, passwordProperties(user, user.password()));
    }

    private static Map<String, Object> passwordProperties(TestUser user, String password) {
        return Map.of("identifier", Map.of("type", "m.id.user", "user", user.localpart()), "password", password);
    }
}
