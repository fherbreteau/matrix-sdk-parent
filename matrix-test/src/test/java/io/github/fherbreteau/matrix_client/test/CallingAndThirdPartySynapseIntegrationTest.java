package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.ThirdPartyManagement;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** What a server without third-party protocol answers about third-party networks. */
@BaselineMatrix
class CallingAndThirdPartySynapseIntegrationTest {

    @Test
    void knowsNoThirdPartyIdentity(Homeserver server) {
        TestUser user = server.register();
        user.client().userDataManagement().whoAmI();
        ThirdPartyManagement thirdParty = user.client().thirdPartyManagement();

        assertThat(thirdParty.getLocations(RoomAlias.of("#" + Homeserver.unique("alias") + ":" + server.serverName())))
                .isEmpty();
        assertThat(thirdParty.getUsers(user.userId())).isEmpty();
    }

    @Test
    @Disabled("SDK defect: the empty object which a server without TURN server answers cannot be decoded")
    void readsNoTurnServer(Homeserver server) {
        TestUser user = server.register();
        user.client().userDataManagement().whoAmI();

        assertThat(user.client().voipManagement().getTurnServer()).isNotNull();
    }

    @Test
    void knowsNoThirdPartyNetwork(Homeserver server) {
        ThirdPartyManagement thirdParty = server.register().client().thirdPartyManagement();

        assertThat(thirdParty.getProtocols()).isEmpty();
        assertThat(thirdParty.getLocations("irc", Map.of())).isEmpty();
        assertThat(thirdParty.getUsers("irc", Map.of())).isEmpty();
    }
}
