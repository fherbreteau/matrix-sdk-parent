package io.github.fherbreteau.matrix_client.model.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.state.room.Member;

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
        Map<String, Object> nested = new java.util.LinkedHashMap<>();
        nested.put("z", 1);
        nested.put("a", null);
        Map<String, Object> mutable = new java.util.LinkedHashMap<>();
        mutable.put("body", "hello");
        mutable.put("nested", nested);
        java.util.List<Object> rawList = new java.util.ArrayList<>();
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
        java.util.List<Object> listFrozen = (java.util.List<Object>) unknown.content().get("list");
        UnsupportedOperationException listAdd = catchThrowableOfType(UnsupportedOperationException.class,
                () -> listFrozen.add("y"));
        assertThat(listAdd).isNotNull();
    }

    @Test
    void typedEventContentCollectionsAreDefensivelyCopiedAndImmutable() {
        java.util.List<String> via = new java.util.ArrayList<>(java.util.List.of("a.example.org", "b.example.org"));
        java.util.Map<String, Object> extras = new java.util.LinkedHashMap<>();
        extras.put("custom", "value");

        io.github.fherbreteau.matrix_client.model.events.space.SpaceChild child = new io.github.fherbreteau.matrix_client.model.events.space.SpaceChild(
                null, true, via, extras);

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
        java.util.List<io.github.fherbreteau.matrix_client.model.EventId> pinned = new java.util.ArrayList<>();
        pinned.add(new EventId("$b"));
        pinned.add(null);
        pinned.add(new EventId("$a"));

        io.github.fherbreteau.matrix_client.model.events.state.room.PinnedEvents event = new io.github.fherbreteau.matrix_client.model.events.state.room.PinnedEvents(
                pinned, Map.of());

        assertThat(event.pinned()).containsExactly(new EventId("$b"), null, new EventId("$a"));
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
