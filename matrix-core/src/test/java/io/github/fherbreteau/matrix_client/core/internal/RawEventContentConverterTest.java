package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.account.PushRules;
import io.github.fherbreteau.matrix_client.model.events.call.CallCandidates;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.events.ephemeral.Receipt;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.state.room.Topic;
import io.github.fherbreteau.matrix_client.model.events.state.room.CanonicalAlias;
import io.github.fherbreteau.matrix_client.model.events.state.room.Policy;
import io.github.fherbreteau.matrix_client.model.events.state.room.PowerLevels;
import io.github.fherbreteau.matrix_client.model.events.state.room.ServerAcl;
import io.github.fherbreteau.matrix_client.model.events.space.SpaceChild;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import io.github.fherbreteau.matrix_client.model.room.Direction;

class RawEventContentConverterTest {

    private final RawEventContentConverter converter = new RawEventContentConverter();

    @Test
    void convertsPushRulesAndIgnoresHistoricalActions() {
        Map<String, Object> rule = Map.of("rule_id", "r", "default", true, "enabled", true, "actions",
                List.of("dont_notify", "notify", Map.of("set_tweak", "sound", "value", "default"), "coalesce",
                        Map.of("set_tweak", "highlight")));

        PushRules rules = converter.convert(Map.of("global", Map.of("override", List.of(rule))), PushRules.class);

        assertThat(rules.global().override().getFirst().actions()).containsExactly(new PushAction.Notify(),
                new PushAction.SetTweak("sound", new PushValue.StringValue("default")),
                new PushAction.SetTweak("highlight", null));
    }

    @Test
    void convertsNamespacedKeysOfModelRecordsOnly() {
        TextMessage message = converter.convert(
                Map.of("msgtype", "m.text", "body", "hi", "m.mentions", Map.of("room", true), "m.relates_to",
                        Map.of("m.in_reply_to", Map.of("event_id", "$event")), "mNewContent", Map.of()),
                TextMessage.class);

        assertThat(message.mMentions().room()).isTrue();
        assertThat(message.mRelatesTo().mInReplyTo().eventId()).isEqualTo(new EventId("$event"));
        assertThat(message.otherProperties()).containsOnlyKeys("mNewContent");
        assertThat(converter
                .convert(Map.of("topic", "t", "m.topic", Map.of("m.text", List.of(Map.of("body", "t")))), Topic.class)
                .mTopic().mText()).hasSize(1);
        assertThat(converter.convert(Map.of("m_value", "v"), ApplicationFixture.class).mValue()).isEqualTo("v");
    }

    @Test
    void readsApplicationRecordsUnderTheirComponentNames() {
        NamedLikeNamespacedFixture fixture = converter.convert(Map.of("homeServer", "a", "mRead", "b"),
                NamedLikeNamespacedFixture.class);
        LegacyReceiptFixture receipts = converter.convert(Map.of("m.read", "a", "m_read_private", "b"),
                LegacyReceiptFixture.class);

        assertThat(fixture).isEqualTo(new NamedLikeNamespacedFixture("a", "b"));
        assertThat(receipts).isEqualTo(new LegacyReceiptFixture("a", "b"));
    }

    private record ApplicationFixture(String mValue) {
    }

    private record NamedLikeNamespacedFixture(String homeServer, String mRead) {
    }

    private record LegacyReceiptFixture(String m_read, String m_read_private) {
    }

    @Test
    void convertsNestedRecordsWireNamesIdentifiersAndEnums() {
        CallCandidates candidates = converter.convert(
                Map.of("call_id", "call", "party_id", "party", "version", "1", "candidates", List
                        .of(Map.of("candidate", "candidate", "sdpMLineIndex", new BigDecimal("2"), "sdpMid", "audio"))),
                CallCandidates.class);

        assertThat(candidates.candidates()).containsExactly(new CallCandidates.Candidate("candidate", 2, "audio"));
        assertThat(candidates.version()).isEqualTo(CallVersion.V1);
        assertThat(converter.convert(Map.of("value", 7), PushFixture.class).value())
                .isEqualTo(new PushValue.IntegerValue(7));
        assertThat(converter.convert(Map.of("direction", "f"), DirectionFixture.class).direction())
                .isEqualTo(Direction.FORWARD);
        Receipt receipt = converter.convert(
                Map.of("$event:example.org",
                        Map.of("m.read", Map.of("@alice:example.org", Map.of("ts", new BigDecimal("12"))))),
                Receipt.class);
        assertThat(receipt.receipts()).containsKey(new EventId("$event:example.org"));
    }

    @Test
    void flattensUnknownAndTypedOtherPropertiesAndKeepsMapContent() {
        Policy.PublicKeys keys = converter.convert(Map.of("ed25519", "key", "key-id", "value"),
                Policy.PublicKeys.class);
        assertThat(keys.otherProperties()).containsEntry("key-id", "value");

        PowerLevels.Notifications notifications = converter.convert(Map.of("room", 50, "custom", 10L),
                PowerLevels.Notifications.class);
        assertThat(notifications.otherProperties()).containsEntry("custom", 10);

        Receipt receipt = converter.convert(Map.of("$event:example.org", Map.of()), Receipt.class);
        assertThat(receipt.receipts()).containsKey(new EventId("$event:example.org"));
    }

    @Test
    void preservesExplicitNullAndAppliesFieldSpecificTolerance() {
        Map<String, Object> nullBaseUrl = new LinkedHashMap<>();
        nullBaseUrl.put("base_url", null);
        IdentityServer explicitNull = converter.convert(nullBaseUrl, IdentityServer.class);
        assertThat(explicitNull.baseUrl()).isInstanceOf(IdentityServer.BaseUrl.NoIdentityServer.class);
        assertThat(converter.convert(Map.of("base_url", "https://identity.example"), IdentityServer.class).baseUrl())
                .isInstanceOf(IdentityServer.BaseUrl.Url.class);

        Map<String, Object> invalidAcl = new LinkedHashMap<>();
        invalidAcl.put("allow_ip_literals", "invalid");
        assertThat(converter.convert(invalidAcl, ServerAcl.class).allowIpLiterals()).isTrue();

        assertThat(converter.convert(Map.of("order", "bad\u0001", "via", List.of("example.org")), SpaceChild.class)
                .order()).isNull();
        assertThat(converter.convert(Map.of("alias", ""), CanonicalAlias.class).alias()).isNull();
        Map<String, Object> nullPushValue = new LinkedHashMap<>();
        nullPushValue.put("value", null);
        assertThat(converter.convert(nullPushValue, PushFixture.class).value()).isInstanceOf(PushValue.NullValue.class);
    }

    @Test
    void rejectsNumbersThatDoNotExactlyFitAndWrongJsonTypes() {
        Map<String, Object> invalidData = Map.of("notifications", Map.of("room", 1.5));
        assertThatThrownBy(() -> converter.convert(invalidData, PowerLevelsFixture.class))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(converter.convert(Map.of("order", 1, "via", List.of("hs")), SpaceChild.class).order()).isNull();
        Map<String, Object> invalidData2 = Map.of("direction", 1);
        assertThatThrownBy(() -> converter.convert(invalidData2, DirectionFixture.class))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void convertsNonIdentifierSingleStringRecordsThroughTheRecordFallback() {
        assertThat(converter.convert(Map.of("value", "plain"), NonIdentifierFixture.class))
                .isEqualTo(new NonIdentifierFixture("plain"));
        assertThat(converter.convert(Map.of("email", "alice@example.org"), EmailFixture.class).email())
                .isEqualTo(new io.github.fherbreteau.matrix_client.model.account.EmailAddress("alice@example.org"));
    }

    private record NonIdentifierFixture(String value) {
    }

    private record EmailFixture(io.github.fherbreteau.matrix_client.model.account.EmailAddress email) {
    }

    private record DirectionFixture(Direction direction) {
    }

    private record PushFixture(PushValue value) {
    }

    private record PowerLevelsFixture(PowerLevels.Notifications notifications) {
    }

}
