package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.ThirdPartyManagement;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;

/** What a server without third-party protocol answers about third-party networks. */
@BaselineMatrix
class CallingAndThirdPartySynapseIntegrationTest {

    @Test
    void knowsNoThirdPartyNetwork(Homeserver server) {
        ThirdPartyManagement thirdParty = server.register().client().thirdPartyManagement();

        assertThat(thirdParty.getProtocols()).isEmpty();
        assertThat(thirdParty.getLocations("irc", Map.of())).isEmpty();
        assertThat(thirdParty.getUsers("irc", Map.of())).isEmpty();
    }
}
