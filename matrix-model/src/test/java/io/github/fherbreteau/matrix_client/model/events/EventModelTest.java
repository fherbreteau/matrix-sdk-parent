package io.github.fherbreteau.matrix_client.model.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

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

    private static ClientEvent event(String stateKey, ClientEvent.UnsignedData unsigned) {
        return new ClientEvent(CONTENT, EVENT_ID, TIMESTAMP, null, ROOM_ID, SENDER, stateKey, "m.room.message",
                unsigned);
    }

    private static ClientEventWithoutRoomId syncEvent(String stateKey, ClientEventWithoutRoomId.UnsignedData unsigned) {
        return new ClientEventWithoutRoomId(CONTENT, EVENT_ID, TIMESTAMP, null, SENDER, stateKey, "m.room.message",
                unsigned);
    }
}
