package io.github.fherbreteau.matrix_client.tck.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.lang.reflect.RecordComponent;
import java.util.stream.Stream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.profile.UserProfileResponse;
import io.github.fherbreteau.matrix_client.model.receipt.SetReadMarkersRequest;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;
import io.github.fherbreteau.matrix_client.model.events.e2ee.MegolmV1Encrypted;
import io.github.fherbreteau.matrix_client.model.events.ephemeral.Receipt;
import io.github.fherbreteau.matrix_client.model.events.e2ee.UnknownEncrypted;
import io.github.fherbreteau.matrix_client.model.events.message.AudioMessage;
import io.github.fherbreteau.matrix_client.model.events.message.EmoteMessage;
import io.github.fherbreteau.matrix_client.model.events.message.FileMessage;
import io.github.fherbreteau.matrix_client.model.events.message.ImageMessage;
import io.github.fherbreteau.matrix_client.model.events.message.KeyVerificationRequestMessage;
import io.github.fherbreteau.matrix_client.model.events.message.LocationMessage;
import io.github.fherbreteau.matrix_client.model.events.message.NoticeMessage;
import io.github.fherbreteau.matrix_client.model.events.message.Reaction;
import io.github.fherbreteau.matrix_client.model.events.message.ServerNoticeMessage;
import io.github.fherbreteau.matrix_client.model.events.message.Sticker;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.message.UnknownRoomMessage;
import io.github.fherbreteau.matrix_client.model.events.message.VideoMessage;
import io.github.fherbreteau.matrix_client.model.events.state.room.Create;
import io.github.fherbreteau.matrix_client.model.events.state.room.Topic;
import io.github.fherbreteau.matrix_client.model.events.verification.ReciprocateV1VerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.SasV1VerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.UnknownVerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationAccept;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationCancel;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationDone;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationKey;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationMac;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationReady;
import io.github.fherbreteau.matrix_client.model.events.BasicEvent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;

/**
 * Shared contract for event content decoding across all JSON codec providers: ordered raw maps, null preservation,
 * raw-tree immutability, wire-name mapping, extra-property behavior, and consistent event conversion outcomes.
 */
public abstract class EventContentContractTest extends JsonCodecContractTest {

    /** Returns the codec implementation under test. */
    protected abstract JsonCodec codec();

    private static Stream<Map.Entry<Class<?>, String>> namespacedKeyPayloads() {
        return Stream.of(Map.<Class<?>, String>entry(SetReadMarkersRequest.class, """
                {"m.fully_read":"$a","m.read":"$b","m.read.private":"$c"}
                """), Map.<Class<?>, String>entry(Receipt.EventReceipts.class, """
                {"m.read":{"@alice:example.org":{"ts":1}},"m.read.private":{"@bob:example.org":{"ts":2}}}
                """),
                Map.<Class<?>, String>entry(TextMessage.class,
                        """
                                {"msgtype":"m.text","body":"hi","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(EmoteMessage.class,
                        """
                                {"msgtype":"m.emote","body":"hi","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(NoticeMessage.class,
                        """
                                {"msgtype":"m.notice","body":"hi","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(AudioMessage.class,
                        """
                                {"msgtype":"m.audio","body":"hi","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(FileMessage.class,
                        """
                                {"msgtype":"m.file","body":"hi","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(ImageMessage.class,
                        """
                                {"msgtype":"m.image","body":"hi","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(VideoMessage.class,
                        """
                                {"msgtype":"m.video","body":"hi","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(UnknownRoomMessage.class,
                        """
                                {"msgtype":"com.example.message","body":"hi","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(LocationMessage.class,
                        """
                                {"msgtype":"m.location","body":"hi","geo_uri":"geo:1,2","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(ServerNoticeMessage.class,
                        """
                                {"msgtype":"m.server_notice","body":"hi","server_notice_type":"m.server_notice.usage_limit_reached","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(KeyVerificationRequestMessage.class,
                        """
                                {"msgtype":"m.key.verification.request","body":"hi","from_device":"DEVICE","to":"@bob:example.org","methods":["m.sas.v1"],"m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(Sticker.class,
                        """
                                {"body":"hi","info":{},"url":"mxc://example.org/abc","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}},"m.mentions":{"user_ids":["@alice:example.org"],"room":true},"m.new_content":{"msgtype":"m.text","body":"edited"}}
                                """),
                Map.<Class<?>, String>entry(Reaction.class,
                        """
                                {"m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(MegolmV1Encrypted.class,
                        """
                                {"algorithm":"m.megolm.v1.aes-sha2","ciphertext":"c","session_id":"s","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(UnknownEncrypted.class,
                        """
                                {"algorithm":"com.example.algorithm","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(ReciprocateV1VerificationStart.class,
                        """
                                {"from_device":"DEVICE","method":"m.reciprocate.v1","secret":"s","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(SasV1VerificationStart.class,
                        """
                                {"from_device":"DEVICE","method":"m.sas.v1","hashes":["sha256"],"key_agreement_protocols":["curve25519"],"message_authentication_codes":["hkdf-hmac-sha256.v2"],"short_authentication_string":["decimal"],"m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(UnknownVerificationStart.class,
                        """
                                {"from_device":"DEVICE","method":"com.example.method","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(VerificationAccept.class,
                        """
                                {"commitment":"c","hash":"sha256","key_agreement_protocol":"curve25519","message_authentication_code":"hkdf-hmac-sha256.v2","method":"m.sas.v1","short_authentication_string":["decimal"],"m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(VerificationCancel.class,
                        """
                                {"code":"m.user","reason":"r","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(VerificationDone.class,
                        """
                                {"m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(VerificationKey.class,
                        """
                                {"key":"k","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(VerificationMac.class,
                        """
                                {"keys":"k","mac":{},"m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(VerificationReady.class,
                        """
                                {"from_device":"DEVICE","methods":["m.sas.v1"],"m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                                """),
                Map.<Class<?>, String>entry(Create.class, """
                        {"room_version":"11","m.federate":false}
                        """), Map.<Class<?>, String>entry(Topic.class, """
                        {"topic":"t","m.topic":{"m.text":[{"body":"t","mimetype":"text/plain"}]}}
                        """), Map.<Class<?>, String>entry(UserProfileResponse.class, """
                        {"m.tz":"Europe/Paris"}
                        """),
                Map.<Class<?>, String>entry(CapabilitiesResponse.Capabilities.class,
                        """
                                {"m.3pid_changes":{"enabled":true},"m.account_moderation":{"lock":true,"suspend":false},"m.change_password":{"enabled":true},"m.forget_forced_upon_leave":{"enabled":true},"m.get_login_token":{"enabled":true},"m.profile_fields":{"enabled":true},"m.room_versions":{"default":"11","available":{"11":"stable"}},"m.set_avatar_url":{"enabled":true},"m.set_displayname":{"enabled":true}}
                                """),
                Map.<Class<?>, String>entry(SyncResponse.RoomSummary.class, """
                        {"m.heroes":["@alice:example.org"],"m.invited_member_count":1,"m.joined_member_count":2}
                        """));
    }

    @TestFactory
    Stream<DynamicTest> roundTripsNamespacedKeysUnderTheirSpecifiedNames() {
        return namespacedKeyPayloads().map(payload -> DynamicTest.dynamicTest(payload.getKey().getSimpleName(),
                () -> assertNamespacedRoundTrip(payload.getKey(), payload.getValue())));
    }

    private void assertNamespacedRoundTrip(Class<?> type, String json) throws ReflectiveOperationException {
        Map<?, ?> source = codec().deserialize(json, Map.class);

        Object decoded = codec().deserialize(json, type);
        Map<String, Object> written = readObject(codec().serialize(decoded));

        for (RecordComponent component : type.getRecordComponents()) {
            if (component.getName().equals("otherProperties")) {
                assertThat((Map<?, ?>) component.getAccessor().invoke(decoded)).isNullOrEmpty();
            }
        }
        assertThat(namespacedKeys(written)).containsAll(namespacedKeys(source));
        assertThat(written.keySet()).map(String::valueOf)
                .noneMatch(key -> key.startsWith("m_") || key.matches("m[A-Z].*"));
    }

    // Paths of the "m." keys holding a value, at every level
    private static Set<String> namespacedKeys(Object value) {
        Set<String> paths = new HashSet<>();
        collectNamespacedKeys(value, "", paths);
        return paths;
    }

    private static void collectNamespacedKeys(Object value, String path, Set<String> paths) {
        if (value instanceof Map<?, ?> map) {
            map.forEach((key, item) -> {
                String child = path + "/" + key;
                if (item != null && String.valueOf(key).startsWith("m.")) {
                    paths.add(child);
                }
                collectNamespacedKeys(item, child, paths);
            });
        } else if (value instanceof List<?> list) {
            list.forEach(item -> collectNamespacedKeys(item, path + "[]", paths));
        }
    }

    @Test
    void writesNestedNamespacedKeys() {
        String json = """
                {"msgtype":"m.text","body":"hi","m.relates_to":{"rel_type":"m.thread","event_id":"$root","is_falling_back":true,"m.in_reply_to":{"event_id":"$last"}}}
                """;

        String written = codec().serialize(codec().deserialize(json, TextMessage.class));

        assertThat(written).contains("\"m.in_reply_to\"").doesNotContain("m_in_reply_to");
    }

    @Test
    void omitsAbsentNamespacedKeys() {
        TextMessage message = new TextMessage("hi", null, null, null, null, null, null);

        Map<?, ?> written = codec().deserialize(codec().serialize(message), Map.class);
        String capabilities = codec().serialize(codec().deserialize("{}", CapabilitiesResponse.Capabilities.class));
        String summary = codec().serialize(codec().deserialize("{}", SyncResponse.RoomSummary.class));

        assertThat(written.keySet()).map(String::valueOf).noneMatch(key -> key.startsWith("m."))
                .noneMatch(key -> key.startsWith("m_"));
        assertThat(capabilities).doesNotContain("\"m.");
        assertThat(summary).doesNotContain("\"m.");
    }

    @Test
    void doesNotReadOtherSpellingsOfNamespacedKeys() {
        String json = """
                {"msgtype":"m.text","body":"hi","m_mentions":{"room":true},"mMentions":{"room":true}}
                """;

        TextMessage message = codec().deserialize(json, TextMessage.class);

        assertThat(message.mMentions()).isNull();
        assertThat(message.otherProperties()).containsOnlyKeys("m_mentions", "mMentions");
    }

    @Test
    void keepsUnprefixedLoginFlowKey() {
        LoginFlowsResponse.LoginFlow flow = codec().deserialize("{\"type\":\"m.login.token\",\"get_login_token\":true}",
                LoginFlowsResponse.LoginFlow.class);

        assertThat(flow.getLoginToken()).isTrue();
        assertThat(codec().serialize(flow)).contains("\"get_login_token\"").doesNotContain("m.get_login_token");
    }

    @Test
    void keepsTheNamingOfApplicationRecords() {
        Map<String, Object> written = readObject(codec().serialize(new ApplicationContent(null, "x")));

        assertThat(written).containsKeys("m_value", "change_password");
    }

    private Map<String, Object> readObject(String json) {
        return codec().deserialize(json, new TypeRef<Map<String, Object>>() {
        });
    }

    private record ApplicationContent(String mValue, String changePassword) {
    }

    @Test
    void decodesEventContentAsOrderedRawMapPreservingKeyOrder() {
        String json = "{\"type\":\"m.custom\",\"content\":{\"z\":1,\"a\":2,\"m\":3}}";

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        assertThat(event.content().keySet()).containsExactly("z", "a", "m");
    }

    @Test
    void decodesNestedEventContentPreservingOrderAtEveryLevel() {
        String json = "{\"type\":\"m.custom\",\"content\":{\"outer\":{\"y\":1,\"b\":2}}}";

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        @SuppressWarnings("unchecked")
        Map<String, Object> outer = (Map<String, Object>) event.content().get("outer");
        assertThat(outer.keySet()).containsExactly("y", "b");
    }

    @Test
    void preservesJsonNullValuesInEventContent() {
        String json = "{\"type\":\"m.custom\",\"content\":{\"present\":null,\"other\":1}}";

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        assertThat(event.content()).containsKey("present");
        assertThat(event.content().get("present")).isNull();
    }

    @Test
    void decodedEventContentIsRecursivelyImmutable() {
        String json = "{\"type\":\"m.custom\",\"content\":{\"nested\":{\"x\":1},\"list\":[1,2]}}";

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        UnsupportedOperationException topPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> event.content().put("new", "value"));
        assertThat(topPut).isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> nested = (Map<String, Object>) event.content().get("nested");
        UnsupportedOperationException nestedPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> nested.put("new", "value"));
        assertThat(nestedPut).isNotNull();
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) event.content().get("list");
        UnsupportedOperationException listAdd = catchThrowableOfType(UnsupportedOperationException.class,
                () -> list.add(3));
        assertThat(listAdd).isNotNull();
    }

    @Test
    void decodesBasicEventWithRawContentPreservingOrderAndNulls() {
        String json = """
                {"type":"m.custom","content":{"z":1,"a":null,"m":{"y":2,"b":3}}}
                """;

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        assertThat(event.type()).isEqualTo("m.custom");
        assertThat(event.content().keySet()).containsExactly("z", "a", "m");
        assertThat(event.content().get("a")).isNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> nested = (Map<String, Object>) event.content().get("m");
        assertThat(nested.keySet()).containsExactly("y", "b");
    }

    @Test
    void unknownEventContentIsRecursivelyImmutableAndPreservesOrderAndNulls() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("z", 1);
        nested.put("a", null);
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("body", "hello");
        content.put("nested", nested);
        List<Object> rawList = new ArrayList<>();
        rawList.add("x");
        rawList.add(null);
        content.put("list", rawList);

        UnknownEventContent unknown = new UnknownEventContent("com.example.custom", content);

        assertThat(unknown.content()).isEqualTo(content);
        assertThat(unknown.content().keySet()).containsExactly("body", "nested", "list");
        UnsupportedOperationException topPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> unknown.content().put("new", "value"));
        assertThat(topPut).isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> frozenNested = (Map<String, Object>) unknown.content().get("nested");
        assertThat(frozenNested.get("a")).isNull();
        UnsupportedOperationException nestedPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> frozenNested.put("new", "value"));
        assertThat(nestedPut).isNotNull();
        @SuppressWarnings("unchecked")
        List<Object> frozenList = (List<Object>) unknown.content().get("list");
        assertThat(frozenList).containsExactly("x", null);
        UnsupportedOperationException listAdd = catchThrowableOfType(UnsupportedOperationException.class,
                () -> frozenList.add("y"));
        assertThat(listAdd).isNotNull();
    }

    @Test
    void modelWireNamesAndExtraPropertiesRoundTripConsistently() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("display_name", "Alice");
        value.put("avatar_url", "mxc://example.org/abc");
        value.put("unknown_extra", 42);

        String json = codec().serialize(value);
        assertThat(json).contains("\"display_name\":\"Alice\"", "\"unknown_extra\":42");

        Map<String, Object> decoded = codec().deserialize(json, new TypeRef<Map<String, Object>>() {
        });
        assertThat(decoded).containsEntry("display_name", "Alice");
        assertThat(decoded.get("unknown_extra")).isInstanceOfSatisfying(Number.class,
                number -> assertThat(number.intValue()).isEqualTo(42));
    }
}
