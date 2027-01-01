package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import io.github.fherbreteau.matrix_client.core.InteractiveAuthentication;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse.FlowInformation;
import io.github.fherbreteau.matrix_client.model.device.Device;
import org.junit.jupiter.api.Test;

@EnableMatrix(image = "matrixdotorg/synapse:v1.164.1")
class InteractiveAuthenticationSynapseIntegrationTest {

    private static final String PASSWORD = "m.login.password";

    @Test
    void deletesADeviceWithAPasswordStage(MatrixServer server) throws Exception {
        try (MatrixClient client = login(server); MatrixClient other = login(server)) {
            DeviceId device = other.userDataManagement().whoAmI().deviceId();
            client.userDataManagement().whoAmI();

            InteractiveAuthentication<Void> flow = InteractiveAuthentication.startAction(client,
                    auth -> client.deviceManagement().deleteDevice(device, auth));

            assertThat(flow.isComplete()).isFalse();
            assertThat(flow.flows()).extracting(FlowInformation::stages).anyMatch(stages -> stages.contains(PASSWORD));

            assertThat(flow.submit(PASSWORD, password(server, "wrong password"))).isFalse();
            assertThat(flow.errorCode()).isEqualTo("M_FORBIDDEN");
            assertThat(flow.submit(PASSWORD, password(server, server.password()))).isTrue();
            assertThat(client.deviceManagement().listDevices()).extracting(Device::deviceId).doesNotContain(device);
        }
    }

    private static Map<String, Object> password(MatrixServer server, String password) {
        return Map.of("identifier", Map.of("type", "m.id.user", "user", server.username()), "password", password);
    }

    private static MatrixClient login(MatrixServer server) {
        return MatrixClientFactory.factory(server.baseUri()).jsonCodex(new Jackson2JsonCodec())
                .transport(new JdkHttpTransport()).withUsernamePassword(server.username(), server.password()).build();
    }
}
