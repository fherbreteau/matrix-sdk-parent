package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ActionsBody;
import io.github.fherbreteau.matrix_client.core.internal.model.EnabledBody;
import io.github.fherbreteau.matrix_client.core.internal.model.PushRulesResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.PushersResponse;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.push.NotificationsResponse;
import io.github.fherbreteau.matrix_client.model.push.PushRule;
import io.github.fherbreteau.matrix_client.model.push.PushRuleset;
import io.github.fherbreteau.matrix_client.model.push.SetPushRuleRequest;
import io.github.fherbreteau.matrix_client.model.receipt.SetReadMarkersRequest;
import io.github.fherbreteau.matrix_client.model.typing.SetTypingRequest;

class PushManagementImplTest extends ManagementTestSupport {
    private PushManagementImpl management() {
        return new PushManagementImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void exercisesRulesPushersNotificationsAndRoomSignals() {
        PushRule rule = new PushRule(List.of(), false, true, "rule", null, null);
        PushRuleset ruleset = new PushRuleset(null, List.of(rule), null, null, null);
        codec.values.put(PushRulesResponse.class, new PushRulesResponse(ruleset));
        codec.values.put(PushRule.class, rule);
        codec.values.put(ActionsBody.class, new ActionsBody(List.of()));
        codec.values.put(EnabledBody.class, new EnabledBody(true));
        codec.values.put(PushersResponse.class, new PushersResponse(List.of()));
        NotificationsResponse notifications = new NotificationsResponse(null, List.of());
        codec.values.put(NotificationsResponse.class, notifications);
        PushManagementImpl management = management();

        assertThat(management.getPushRules()).isEqualTo(ruleset);
        assertThat(management.getPushRule("override", "rule")).isEqualTo(rule);
        management.setPushRule("override", "new", "before", null, new SetPushRuleRequest(List.of(), null, null));
        assertThat(transport.request.url().getRawQuery()).isEqualTo("before=before");
        SetPushRuleRequest request = new SetPushRuleRequest(List.of(), null, null);
        assertThatThrownBy(() -> management.setPushRule("override", "new", "a", "b", request))
                .isInstanceOf(IllegalArgumentException.class);
        management.deletePushRule("override", "rule");
        assertThat(management.getPushRuleActions("override", "rule")).isEmpty();
        management.setPushRuleActions("override", "rule", List.of());
        assertThat(management.isPushRuleEnabled("override", "rule")).isTrue();
        management.setPushRuleEnabled("override", "rule", false);
        assertThat(management.getPushers()).isEmpty();
        assertThat(management.getNotifications("token", 2, "[room]")).isEqualTo(notifications);
        assertThat(transport.request.url().getRawQuery()).contains("from=token", "limit=2", "only=%5Broom%5D");
        management.getNotifications(null, null, null);
        assertThat(transport.request.url().getRawQuery()).isNull();
        management.sendReceipt(new RoomId("!room:example.org"), "m.read", new EventId("$event"), "thread");
        assertThat(transport.request.url().getRawPath()).contains("/receipt/m.read/");
        management.setReadMarkers(new RoomId("!room:example.org"), new SetReadMarkersRequest(null, null, null));
        management.setTyping(new RoomId("!room:example.org"), new SetTypingRequest(true, null));
        assertThat(transport.request.url().getRawPath()).endsWith("/typing/%40alice%3Aexample.org");
    }

    @Test
    void requestsAllPushRulesWithTheTrailingSlashOfTheSpecifiedPath() {
        codec.values.put(PushRulesResponse.class, new PushRulesResponse(new PushRuleset(null, null, null, null, null)));

        management().getPushRules();

        assertThat(transport.request.url().getRawPath()).endsWith("/_matrix/client/v3/pushrules/");
    }

    @Test
    void mapsFailuresAndValidatesRuleFields() {
        PushManagementImpl management = management();
        assertThatThrownBy(() -> management.getPushRule(" ", "rule")).isInstanceOf(IllegalArgumentException.class);
        RoomId roomId = new RoomId("!room:example.org");
        EventId eventId = new EventId("$event");
        assertThatThrownBy(() -> management.sendReceipt(roomId, " ", eventId, null))
                .isInstanceOf(IllegalArgumentException.class);
        failWithForbidden();
        assertThatThrownBy(management::getPushers).isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> management.deletePushRule("override", "rule"))
                .isInstanceOf(ForbiddenMatrixException.class);
    }
}
