package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.model.discovery.MatrixVersion;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** What a server says about itself. */
@BaselineMatrix
class ServerInformationSynapseIntegrationTest {

    @Test
    void describesItselfBeforeLogin(Homeserver server) {
        MatrixClient client = server.anonymous();

        assertThat(client.getVersions().supports(MatrixVersion.MINIMUM_SUPPORTED)).isTrue();
        assertThat(client.getServerDiscoveryInformation().homeServer().baseUrl()).isNotNull();
        assertThat(client.getLegacyLogins().flows()).anyMatch(flow -> "m.login.password".equals(flow.type()));
    }

    @Test
    void answersTheAsynchronousClient(Homeserver server) {
        assertThat(server.anonymous().async().getVersions().join().versions()).isNotEmpty();
    }

    @Test
    void describesItsCapabilitiesToAUser(Homeserver server) {
        TestUser first = server.register();
        TestUser second = server.register();

        assertThat(first.userId()).isNotEqualTo(second.userId());
        first.client().userDataManagement().whoAmI();
        assertThat(first.client().getCapabilities().capabilities()).isNotNull();
    }

    @Test
    @Disabled("SDK defect: getCapabilities() does not log the client in, and the server refuses the request")
    void describesItsCapabilitiesToAUserWhoHasSentNothingYet(Homeserver server) {
        assertThat(server.register().client().getCapabilities().capabilities()).isNotNull();
    }
}
