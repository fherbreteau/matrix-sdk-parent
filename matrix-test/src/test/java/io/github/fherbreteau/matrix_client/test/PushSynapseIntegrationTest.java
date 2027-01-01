package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.PushManagement;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushRule;
import io.github.fherbreteau.matrix_client.model.push.Pusher;
import io.github.fherbreteau.matrix_client.model.push.PusherData;
import io.github.fherbreteau.matrix_client.model.push.SetPushRuleRequest;
import io.github.fherbreteau.matrix_client.model.push.SetPusherRequest;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** Push rules, pushers and notifications. */
@BaselineMatrix
class PushSynapseIntegrationTest {

    @Test
    void managesAPushRule(Homeserver server) {
        PushManagement push = loggedIn(server).client().pushManagement();
        String ruleId = Homeserver.unique("rule");

        push.setPushRule("room", ruleId, null, null,
                new SetPushRuleRequest(List.of(new PushAction.Notify()), null, null));

        assertThat(push.getPushRules().room()).extracting(PushRule::ruleId).contains(ruleId);
        assertThat(push.getPushRule("room", ruleId).enabled()).isTrue();
        push.setPushRuleEnabled("room", ruleId, false);
        assertThat(push.isPushRuleEnabled("room", ruleId)).isFalse();
        push.setPushRuleActions("room", ruleId, List.of());
        assertThat(push.getPushRuleActions("room", ruleId)).isEmpty();
        push.deletePushRule("room", ruleId);
        assertThat(push.getPushRules().room()).extracting(PushRule::ruleId).doesNotContain(ruleId);
    }

    @Test
    void managesAPusher(Homeserver server) {
        PushManagement push = loggedIn(server).client().pushManagement();
        String pushkey = Homeserver.unique("pushkey");
        PusherData data = new PusherData(URI.create("https://push.example.org/_matrix/push/v1/notify"), null, null);

        push.setPusher(
                new SetPusherRequest(pushkey, "http", "org.example.test", "Test", "Device", null, "en", data, null));

        assertThat(push.getPushers()).extracting(Pusher::pushkey).containsExactly(pushkey);
    }

    @Test
    void listsTheNotificationsOfAUser(Homeserver server) {
        TestUser reader = loggedIn(server);
        TestUser writer = loggedIn(server);
        RoomManagement room = Homeserver.createPublicRoom(writer);
        reader.client().getRoomById(room.roomId()).join();

        EventId sent = room.sendMessage(UUID.randomUUID().toString(),
                new TextMessage("hello " + reader.localpart(), null, null, null, null, null, null));

        assertThat(Homeserver.await(() -> reader.client().pushManagement().getNotifications(null, 10, null),
                response -> !response.notifications().isEmpty()).notifications())
                .anyMatch(notification -> notification.event().eventId().equals(sent));
    }

    private static TestUser loggedIn(Homeserver server) {
        TestUser user = server.register();
        user.client().userDataManagement().whoAmI();
        return user;
    }
}
