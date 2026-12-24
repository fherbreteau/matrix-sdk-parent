package io.github.fherbreteau.matrix_client.model.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.space.SpaceChild;
import io.github.fherbreteau.matrix_client.model.events.state.room.Member;
import io.github.fherbreteau.matrix_client.model.events.state.room.PinnedEvents;
import io.github.fherbreteau.matrix_client.model.events.message.FileMessage;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.message.EmoteMessage;
import io.github.fherbreteau.matrix_client.model.events.e2ee.MegolmV1Encrypted;
import io.github.fherbreteau.matrix_client.model.events.e2ee.OlmV1Encrypted;
import io.github.fherbreteau.matrix_client.model.events.message.AudioMessage;
import io.github.fherbreteau.matrix_client.model.events.message.ImageMessage;
import io.github.fherbreteau.matrix_client.model.events.message.VideoMessage;
import io.github.fherbreteau.matrix_client.model.events.message.NoticeMessage;
import io.github.fherbreteau.matrix_client.model.events.message.LocationMessage;
import io.github.fherbreteau.matrix_client.model.events.message.ServerNoticeMessage;
import io.github.fherbreteau.matrix_client.model.events.message.KeyVerificationRequestMessage;
import io.github.fherbreteau.matrix_client.model.events.verification.ReciprocateV1VerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.SasV1VerificationStart;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import java.net.URI;

class EventModelTest {

    private static final Map<String, Object> CONTENT = Map.of("body", "hello");
    private static final EventId EVENT_ID = new EventId("$event");
    private static final Instant TIMESTAMP = Instant.parse("2026-01-01T00:00:00Z");
    private static final RoomId ROOM_ID = new RoomId("!room:example.org");
    private static final UserId SENDER = new UserId("@alice:example.org");

    @Test
    void roomEventStateAndRedactionPredicatesReflectOptionalFields() {
        ClientEvent ordinary = event(null, null);
        assertThat(ordinary.isState()).isFalse();
        assertThat(ordinary.isRedacted()).isFalse();

        ClientEvent emptyStateKey = event("", null);
        assertThat(emptyStateKey.isState()).isTrue();
        assertThat(emptyStateKey.isRedacted()).isFalse();

        ClientEvent redacted = event(null,
                new ClientEvent.UnsignedData(null, null, null, ordinary, null, null, Map.of()));
        assertThat(redacted.isRedacted()).isTrue();

        ClientEvent notRedacted = event(null,
                new ClientEvent.UnsignedData(null, null, null, null, null, null, Map.of("age", 10)));
        assertThat(notRedacted.isRedacted()).isFalse();
    }

    @Test
    void syncRoomEventStateAndRedactionPredicatesReflectOptionalFields() {
        ClientEventWithoutRoomId ordinary = syncEvent(null, null);
        assertThat(ordinary.isState()).isFalse();
        assertThat(ordinary.isRedacted()).isFalse();

        ClientEventWithoutRoomId emptyStateKey = syncEvent("", null);
        assertThat(emptyStateKey.isState()).isTrue();
        assertThat(emptyStateKey.isRedacted()).isFalse();

        ClientEventWithoutRoomId redacted = syncEvent(null,
                new ClientEventWithoutRoomId.UnsignedData(null, null, null, ordinary, null, null, Map.of()));
        assertThat(redacted.isRedacted()).isTrue();
    }

    @Test
    void eventConstructorsRejectRequiredNullFields() {
        assertThatNullPointerException().isThrownBy(() -> new BasicEvent(null, "m.room.message"));
        assertThatNullPointerException().isThrownBy(() -> new BasicEvent(CONTENT, null));
        assertThatNullPointerException().isThrownBy(() -> new StateEvent(null, "", "m.room.topic"));
        assertThatNullPointerException().isThrownBy(() -> new UnknownEventContent(null, CONTENT));
        assertThatNullPointerException().isThrownBy(() -> new UnknownEventContent("com.example.unknown", null));
        assertThatNullPointerException().isThrownBy(
                () -> new ClientEvent(null, EVENT_ID, TIMESTAMP, null, ROOM_ID, SENDER, null, "m.room.message", null));
        assertThatNullPointerException().isThrownBy(
                () -> new ClientEvent(CONTENT, null, TIMESTAMP, null, ROOM_ID, SENDER, null, "m.room.message", null));
        assertThatNullPointerException().isThrownBy(
                () -> new ClientEvent(CONTENT, EVENT_ID, TIMESTAMP, null, null, SENDER, null, "m.room.message", null));
    }

    @Test
    void stateEventContentRequiresMembershipAndReportsItsEventType() {
        assertThatNullPointerException()
                .isThrownBy(() -> new Member(null, null, null, null, null, null, null, Map.of()));

        Member member = new Member(null, "Alice", null, null, Membership.JOIN, null, null, Map.of());
        assertThat(member.eventType()).isEqualTo(Member.TYPE);
        assertThat(member.membership()).isEqualTo(Membership.JOIN);
    }

    @Test
    void unknownEventContentRetainsItsType() {
        UnknownEventContent unknown = new UnknownEventContent("com.example.custom", CONTENT);
        assertThat(unknown.eventType()).isEqualTo("com.example.custom");
        assertThat(unknown.content()).isEqualTo(CONTENT);
        assertThat(unknown.content()).isNotSameAs(CONTENT);
    }

    @Test
    void rawEventContentIsRecursivelyImmutableAndPreservesOrderAndNulls() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("z", 1);
        nested.put("a", null);
        Map<String, Object> mutable = new LinkedHashMap<>();
        mutable.put("body", "hello");
        mutable.put("nested", nested);
        List<Object> rawList = new ArrayList<>();
        rawList.add("x");
        rawList.add(null);
        mutable.put("list", rawList);

        UnknownEventContent unknown = new UnknownEventContent("com.example.custom", mutable);

        assertThat(unknown.content()).isEqualTo(mutable);
        assertThat(unknown.content().keySet()).containsExactly("body", "nested", "list");
        assertThat(unknown.content().get("nested")).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) unknown.content().get("nested")).get("a")).isNull();
        UnsupportedOperationException topPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> unknown.content().put("new", "value"));
        assertThat(topPut).isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> nestedFrozen = (Map<String, Object>) unknown.content().get("nested");
        UnsupportedOperationException nestedPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> nestedFrozen.put("new", "value"));
        assertThat(nestedPut).isNotNull();
        @SuppressWarnings("unchecked")
        List<Object> listFrozen = (List<Object>) unknown.content().get("list");
        UnsupportedOperationException listAdd = catchThrowableOfType(UnsupportedOperationException.class,
                () -> listFrozen.add("y"));
        assertThat(listAdd).isNotNull();
    }

    @Test
    void typedEventContentCollectionsAreDefensivelyCopiedAndImmutable() {
        List<String> via = new ArrayList<>(List.of("a.example.org", "b.example.org"));
        Map<String, Object> extras = new LinkedHashMap<>();
        extras.put("custom", "value");

        SpaceChild child = new SpaceChild(null, true, via, extras);

        // Mutating the source collections after construction must not affect the record
        via.add("c.example.org");
        extras.put("other", 1);

        assertThat(child.via()).containsExactly("a.example.org", "b.example.org");
        assertThat(child.otherProperties()).containsOnly(Map.entry("custom", "value"));
        UnsupportedOperationException viaAdd = catchThrowableOfType(UnsupportedOperationException.class,
                () -> child.via().add("x"));
        assertThat(viaAdd).isNotNull();
        UnsupportedOperationException extrasPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> child.otherProperties().put("x", "y"));
        assertThat(extrasPut).isNotNull();
    }

    @Test
    void typedEventContentPreservesNullAndOrderInCollections() {
        List<EventId> pinned = new ArrayList<>();
        pinned.add(new EventId("$b"));
        pinned.add(null);
        pinned.add(new EventId("$a"));

        PinnedEvents event = new PinnedEvents(pinned, Map.of());

        assertThat(event.pinned()).containsExactly(new EventId("$b"), null, new EventId("$a"));
    }

    @Test
    void messageRecordsValidateMsgtypeAndFreezeRawMaps() {
        // Wrong msgtype rejected
        assertThatThrownBy(() -> new TextMessage("hi", null, null, null, null, null, "m.wrong", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EmoteMessage("hi", null, null, null, null, null, "m.wrong", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);

        // Convenience constructor sets MSGTYPE
        TextMessage text = new TextMessage("hi", null, null, null, null, null, Map.of());
        assertThat(text.msgtype()).isEqualTo(TextMessage.MSGTYPE);

        // Null raw maps default to empty immutable maps
        FileMessage file = new FileMessage("doc.pdf", null, null, null, null, null, null, null, null, "m.file",
                URI.create("mxc://example.org/abc"), null);
        assertThat(file.mNewContent()).isEmpty();
        assertThat(file.otherProperties()).isEmpty();
        UnsupportedOperationException putEx = catchThrowableOfType(UnsupportedOperationException.class,
                () -> file.otherProperties().put("x", "y"));
        assertThat(putEx).isNotNull();

        // Non-null raw maps are frozen
        Map<String, Object> extras = new LinkedHashMap<>();
        extras.put("k", "v");
        FileMessage file2 = new FileMessage("doc.pdf", null, null, null, null, null, null, null, null, "m.file",
                URI.create("mxc://example.org/abc"), extras);
        extras.put("later", "mutation");
        assertThat(file2.otherProperties()).containsOnly(Map.entry("k", "v"));
    }

    @Test
    void mediaMessageDefaultMethodsComputeCaptionAndFilename() {
        FileMessage withFilename = new FileMessage("caption", null, "original.pdf", null, null, null, null, null, null,
                "m.file", URI.create("mxc://example.org/abc"), Map.of());
        assertThat(withFilename.caption()).isEqualTo("caption");
        assertThat(withFilename.effectiveFilename()).isEqualTo("original.pdf");

        FileMessage noFilename = new FileMessage("doc.pdf", null, null, null, null, null, null, null, null, "m.file",
                URI.create("mxc://example.org/abc"), Map.of());
        assertThat(noFilename.caption()).isNull();
        assertThat(noFilename.effectiveFilename()).isEqualTo("doc.pdf");
    }

    @Test
    void sealedInterfaceDefaultEventTypeReturnsConstant() {
        MegolmV1Encrypted encrypted = new MegolmV1Encrypted("m.megolm.v1.aes-sha2", "cipher", null, null, "sender",
                "session", Map.of());
        assertThat(encrypted.eventType()).isEqualTo("m.room.encrypted");

        SasV1VerificationStart sas = new SasV1VerificationStart(new DeviceId("dev"), List.of(), List.of(), null,
                List.of(), List.of(), null, Map.of());
        assertThat(sas.eventType()).isEqualTo("m.key.verification.start");
    }

    @Test
    void convenienceConstructorsAndValidationCoverAllMessageTypes() {
        // Convenience constructors delegate to the canonical one with MSGTYPE
        AudioMessage audio = new AudioMessage("voice", null, null, null, null, null, null, null, null,
                URI.create("mxc://example.org/audio"), Map.of());
        assertThat(audio.msgtype()).isEqualTo(AudioMessage.MSGTYPE);

        // Wrong algorithm rejected for OlmV1Encrypted
        assertThatThrownBy(() -> new OlmV1Encrypted("m.wrong", Map.of(), "sender", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        // null ciphertext rejected
        assertThatThrownBy(() -> new OlmV1Encrypted(OlmV1Encrypted.ALGORITHM_NAME, null, "sender", Map.of()))
                .isInstanceOf(NullPointerException.class);

        // Convenience constructor for OlmV1Encrypted sets ALGORITHM_NAME
        OlmV1Encrypted olm = new OlmV1Encrypted(Map.of(), "sender", Map.of());
        assertThat(olm.algorithm()).isEqualTo(OlmV1Encrypted.ALGORITHM_NAME);

        // Null ciphertext rejected (already tested above)
    }

    @Test
    void allMessageTypesRejectWrongMsgtypeAndAcceptConvenienceConstructor() {
        URI mxc = URI.create("mxc://example.org/media");
        // Canonical constructors with wrong msgtype
        assertThatThrownBy(
                () -> new ImageMessage("img", null, null, null, null, null, null, null, null, "m.wrong", mxc, Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                () -> new VideoMessage("vid", null, null, null, null, null, null, null, null, "m.wrong", mxc, Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NoticeMessage("note", null, null, null, null, null, "m.wrong", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        IllegalArgumentException locEx = catchThrowableOfType(IllegalArgumentException.class,
                () -> new LocationMessage("loc", URI.create("geo:1,2"), null, null, null, null, "m.wrong", Map.of()));
        assertThat(locEx).isNotNull();
        IllegalArgumentException snEx = catchThrowableOfType(IllegalArgumentException.class,
                () -> new ServerNoticeMessage(null, "notice", null, null, null, null, "m.wrong", "usage", Map.of()));
        assertThat(snEx).isNotNull();
        IllegalArgumentException kvrEx = catchThrowableOfType(IllegalArgumentException.class,
                () -> new KeyVerificationRequestMessage("req", null, null, new DeviceId("dev"), List.of(), null, null,
                        null, "m.wrong", new UserId("@bob:example.org"), Map.of()));
        assertThat(kvrEx).isNotNull();

        // Convenience constructors set MSGTYPE
        ImageMessage image = new ImageMessage("img", null, null, null, null, null, null, null, null, mxc, Map.of());
        assertThat(image.msgtype()).isEqualTo(ImageMessage.MSGTYPE);
        VideoMessage video = new VideoMessage("vid", null, null, null, null, null, null, null, null, mxc, Map.of());
        assertThat(video.msgtype()).isEqualTo(VideoMessage.MSGTYPE);
        NoticeMessage notice = new NoticeMessage("note", null, null, null, null, null, Map.of());
        assertThat(notice.msgtype()).isEqualTo(NoticeMessage.MSGTYPE);
        LocationMessage location = new LocationMessage("loc", URI.create("geo:1,2"), null, null, null, null, Map.of());
        assertThat(location.msgtype()).isEqualTo(LocationMessage.MSGTYPE);
        ServerNoticeMessage serverNotice = new ServerNoticeMessage(null, "notice", null, null, null, null, "usage",
                Map.of());
        assertThat(serverNotice.msgtype()).isEqualTo(ServerNoticeMessage.MSGTYPE);
        KeyVerificationRequestMessage kvr = new KeyVerificationRequestMessage("req", null, null, new DeviceId("dev"),
                List.of(), null, null, null, new UserId("@bob:example.org"), Map.of());
        assertThat(kvr.msgtype()).isEqualTo(KeyVerificationRequestMessage.MSGTYPE);
    }

    @Test
    void verificationStartRejectsWrongMethod() {
        IllegalArgumentException recEx = catchThrowableOfType(IllegalArgumentException.class,
                () -> new ReciprocateV1VerificationStart(new DeviceId("dev"), null, "m.wrong", "secret", null,
                        Map.of()));
        assertThat(recEx).isNotNull();
        ReciprocateV1VerificationStart ok = new ReciprocateV1VerificationStart(new DeviceId("dev"), null,
                ReciprocateV1VerificationStart.METHOD_NAME, "secret", null, Map.of());
        assertThat(ok.method()).isEqualTo(ReciprocateV1VerificationStart.METHOD_NAME);
    }

    @Test
    void typedEventContentRecursivelyFreezesNestedCollectionsAndPreservesNulls() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("key", null);
        List<Object> innerList = new ArrayList<>();
        innerList.add("x");
        innerList.add(null);
        nested.put("items", innerList);
        Map<String, Object> extras = new LinkedHashMap<>();
        extras.put("nested", nested);

        SpaceChild child = new SpaceChild(null, true, List.of(), extras);

        // Mutating the source graph after construction must not affect the record
        nested.put("late", "mutation");
        innerList.add("late");

        @SuppressWarnings("unchecked")
        Map<String, Object> frozenExtras = (Map<String, Object>) child.otherProperties().get("nested");
        assertThat(frozenExtras).containsOnlyKeys("key", "items");
        assertThat(frozenExtras.get("key")).isNull();
        @SuppressWarnings("unchecked")
        List<Object> frozenList = (List<Object>) frozenExtras.get("items");
        assertThat(frozenList).hasSize(2);
        assertThat(frozenList.get(0)).isEqualTo("x");
        assertThat(frozenList.get(1)).isNull();
        assertThatThrownBy(() -> frozenExtras.put("new", 1)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> frozenList.add("new")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void unknownEventContentRejectsMutationOfTheWholeGraph() {
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("body", "hello");
        List<Object> list = new ArrayList<>();
        list.add(null);
        content.put("list", list);

        UnknownEventContent unknown = new UnknownEventContent("com.example.custom", content);
        list.add("late");

        assertThat(unknown.content()).containsOnlyKeys("body", "list");
        @SuppressWarnings("unchecked")
        List<Object> frozen = (List<Object>) unknown.content().get("list");
        assertThat(frozen).hasSize(1);
        assertThat(frozen.get(0)).isNull();
        Map<String, Object> frozenContent = unknown.content();
        assertThatThrownBy(frozenContent::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(frozen::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    private static ClientEvent event(String stateKey, ClientEvent.UnsignedData unsigned) {
        return new ClientEvent(CONTENT, EVENT_ID, TIMESTAMP, null, ROOM_ID, SENDER, stateKey, "m.room.message",
                unsigned);
    }

    private static ClientEventWithoutRoomId syncEvent(String stateKey, ClientEventWithoutRoomId.UnsignedData unsigned) {
        return new ClientEventWithoutRoomId(CONTENT, EVENT_ID, TIMESTAMP, null, SENDER, stateKey, "m.room.message",
                unsigned);
    }
}
