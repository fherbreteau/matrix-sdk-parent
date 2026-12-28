package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.PushManagement;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.discovery.MatrixVersion;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushCondition;
import io.github.fherbreteau.matrix_client.model.push.PushRule;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import io.github.fherbreteau.matrix_client.model.push.SetPushRuleRequest;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;

/**
 * Version-aware behaviour checked against every supported Synapse release of the compatibility matrix. What the server
 * supports is read from its own {@code /versions}, never deduced from the release.
 */
abstract class VersionCompatibilityScenarios {

    static MatrixClient client(MatrixServer server) {
        return client(server, server.username(), server.password());
    }

    static MatrixClient client(MatrixServer server, String username, String password) {
        return MatrixClientFactory.factory(server.baseUri()).jsonCodec(new Jackson2JsonCodec())
                .transport(new JdkHttpTransport()).withUsernamePassword(username, password).build();
    }

    @Test
    void exposesTheAdvertisedVersionsBeforeAndAfterLogin(MatrixServer server) throws Exception {
        try (MatrixClient client = client(server)) {
            VersionsResponse anonymous = client.serverVersions();
            assertThat(anonymous.supports(MatrixVersion.MINIMUM_SUPPORTED)).isTrue();

            client.getJoinedRooms();

            assertThat(client.serverVersions()).isEqualTo(client.getVersions());
        }
    }

    @Test
    void downloadsUploadedMedia(MatrixServer server) throws Exception {
        byte[] content = "compatibility".getBytes(StandardCharsets.UTF_8);
        try (MatrixClient client = client(server)) {
            URI mxc = client.mediaManagement().upload(content, "text/plain", "compatibility.txt");

            Response response = client.mediaManagement().download(mxc.getAuthority(), mxc.getPath().substring(1),
                    false);

            assertThat(response.binaryBody()).isEqualTo(content);
        }
    }

    @Test
    void joinsWithCandidateServers(MatrixServer server) throws Exception {
        String serverName = server.username().substring(server.username().indexOf(':') + 1);
        String alias = "compatibility_" + UUID.randomUUID();
        RoomId roomId = createRoom(server, alias);
        // By alias: RoomIdOrAlias does not accept the domainless room IDs of room version 12.
        try (MatrixClient client = client(server)) {
            RoomManagement joined = client.joinRoom(RoomIdOrAlias.of("#" + alias + ":" + serverName), "compatibility",
                    null, List.of(serverName));

            assertThat(joined.roomId()).isEqualTo(roomId);
        }
    }

    @Test
    void setsAPushRuleAndItsActions(MatrixServer server) throws Exception {
        String ruleId = "compatibility_" + UUID.randomUUID();
        List<PushAction> actions = List.of(new PushAction.Notify(),
                new PushAction.SetTweak("sound", new PushValue.StringValue("default")),
                new PushAction.SetTweak("highlight", null));
        PushCondition condition = new PushCondition("event_property_is", "content.body", null, null,
                new PushValue.StringValue("ping"));
        try (MatrixClient client = client(server)) {
            PushManagement push = client.pushManagement();
            push.setPushRule("override", ruleId, null, null, new SetPushRuleRequest(actions, List.of(condition), null));

            PushRule rule = push.getPushRule("override", ruleId);
            assertThat(rule.actions()).isEqualTo(actions);
            assertThat(rule.conditions()).containsExactly(condition);

            List<PushAction> changed = List.of(new PushAction.SetTweak("highlight", new PushValue.BooleanValue(false)));
            push.setPushRuleActions("override", ruleId, changed);

            assertThat(push.getPushRuleActions("override", ruleId)).isEqualTo(changed);
            // The whole ruleset includes the default rules of the server
            assertThat(push.getPushRules().override()).extracting(PushRule::ruleId).contains(ruleId);
            push.deletePushRule("override", ruleId);
        }
    }

    private static RoomId createRoom(MatrixServer server, String alias) throws Exception {
        try (MatrixClient client = client(server)) {
            return client.createRoom(
                    new CreateRoomRequest(null, null, null, null, null, null, null, null, alias, null, null, null))
                    .roomId();
        }
    }
}
