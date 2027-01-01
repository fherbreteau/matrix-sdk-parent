package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.room.Redaction;
import io.github.fherbreteau.matrix_client.model.events.state.room.Topic;
import io.github.fherbreteau.matrix_client.model.message.EventContextResponse;
import io.github.fherbreteau.matrix_client.model.message.MessagesResponse;
import io.github.fherbreteau.matrix_client.model.message.TimestampToEventResponse;
import io.github.fherbreteau.matrix_client.model.room.Direction;
import io.github.fherbreteau.matrix_client.model.room.InitialSyncResponse;
import io.github.fherbreteau.matrix_client.model.room.RoomSummaryResponse;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** The events and the state of a room. */
@BaselineMatrix
class RoomEventSynapseIntegrationTest {

    @Test
    void sendsAndReadsEvents(Homeserver server) {
        TestUser owner = server.register();
        RoomManagement room = Homeserver.createPrivateRoom(owner);
        Instant before = Instant.now().minusSeconds(60);

        EventId first = room.sendMessage(Homeserver.unique("txn"), text("first"));
        EventId second = room.sendEvent(Homeserver.unique("txn"), text("second"));
        EventId third = room.sendMessage(Homeserver.unique("txn"), text("third"));

        assertThat(room.getEvent(second)).satisfies(event -> {
            assertThat(event.sender()).isEqualTo(owner.userId());
            assertThat(event.content()).containsEntry("body", "second");
        });
        EventContextResponse context = room.getEventContext(second, null, 10);
        assertThat(context.event().eventId()).isEqualTo(second);
        assertThat(context.eventsBefore()).extracting(ClientEvent::eventId).contains(first);
        assertThat(context.eventsAfter()).extracting(ClientEvent::eventId).contains(third);

        MessagesResponse messages = room.getMessages(Direction.BACKWARD, null, context.end(), 50, null);
        assertThat(messages.chunk()).extracting(ClientEvent::eventId).contains(first, second, third);

        TimestampToEventResponse closest = room.getClosestEventToTimestamp(Direction.FORWARD, before);
        assertThat(room.getEvent(closest.eventId()).originServerTs()).isEqualTo(closest.originServerTs());

        InitialSyncResponse initial = room.initialSync();
        assertThat(initial.roomId()).isEqualTo(room.roomId());
        assertThat(initial.membership()).isEqualTo(Membership.JOIN);
        assertThat(initial.state()).extracting(ClientEvent::type).contains("m.room.create");
    }

    @Test
    @Disabled("SDK defect: getMessages() requires from, which is optional since v1.3")
    void readsTheLatestMessagesWithoutAToken(Homeserver server) {
        RoomManagement room = Homeserver.createPrivateRoom(server.register());
        EventId sent = room.sendMessage(Homeserver.unique("txn"), text("latest"));

        assertThat(room.getMessages(Direction.BACKWARD, null, null, 10, null).chunk()).extracting(ClientEvent::eventId)
                .contains(sent);
    }

    @Test
    void redactsEvents(Homeserver server) {
        RoomManagement room = Homeserver.createPrivateRoom(server.register());
        EventId first = room.sendMessage(Homeserver.unique("txn"), text("first"));
        EventId second = room.sendMessage(Homeserver.unique("txn"), text("second"));

        EventId redaction = room.redactEvent(first, Homeserver.unique("txn"), "mistake");
        room.sendRedaction(Homeserver.unique("txn"), new Redaction("mistake", second, null));

        assertThat(room.getEvent(redaction).type()).isEqualTo(Redaction.TYPE);
        assertThat(room.getEvent(first).content()).doesNotContainKey("body");
        assertThat(room.getEvent(second).content()).doesNotContainKey("body");
    }

    @Test
    void sendsAndReadsTheState(Homeserver server) {
        TestUser owner = server.register();
        RoomManagement room = Homeserver.createPrivateRoom(owner);

        EventId sent = room.sendState("", new Topic(null, "the topic", null));

        assertThat(room.getStateContent(Topic.TYPE, "")).isInstanceOfSatisfying(Topic.class,
                topic -> assertThat(topic.topic()).isEqualTo("the topic"));
        assertThat(room.getStateEvent(Topic.TYPE, "").eventId()).isEqualTo(sent);
        assertThat(room.getStates()).extracting(ClientEvent::eventId).contains(sent);
        assertThat(room.getJoinedMembers()).containsOnlyKeys(owner.userId());
        assertThat(room.getMembers(null, Membership.JOIN, null)).extracting(ClientEvent::stateKey)
                .containsExactly(owner.userId().value());
    }

    @Test
    void summarisesARoom(Homeserver server) {
        TestUser owner = server.register();
        RoomManagement room = Homeserver.createPublicRoom(owner);
        String alias = "#" + Homeserver.unique("summary") + ":" + server.serverName();
        room.setAliasName(RoomAlias.of(alias));

        RoomSummaryResponse summary = server.register().client().getRoomSummary(RoomIdOrAlias.of(alias), List.of());

        assertThat(summary.roomId()).isEqualTo(room.roomId());
        assertThat(summary.numJoinedMembers()).isEqualTo(1);
        assertThat(summary.joinRule()).isEqualTo("public");
    }

    @Test
    void reportsARoomAndAnEvent(Homeserver server) {
        TestUser owner = server.register();
        TestUser guest = server.register();
        RoomManagement room = Homeserver.createPublicRoom(owner);
        EventId event = room.sendMessage(Homeserver.unique("txn"), text("offending"));
        RoomManagement reported = guest.client().getRoomById(room.roomId());
        reported.join();

        // The server answers nothing: a success is the only observable result for a user.
        reported.report("spam");
        reported.report(event, "spam");

        assertThat(reported.getEvent(event).eventId()).isEqualTo(event);
    }

    @Test
    void upgradesARoom(Homeserver server) {
        TestUser owner = server.register();
        RoomManagement room = Homeserver.createPrivateRoom(owner);

        RoomManagement upgraded = room.upgrade(null, "11");

        assertThat(upgraded.roomId()).isNotEqualTo(room.roomId());
        assertThat(room.getStateEvent("m.room.tombstone", "").content()).containsEntry("replacement_room",
                upgraded.roomId().value());
        assertThat(upgraded.getStateEvent("m.room.create", "").content()).containsEntry("room_version", "11");
    }

    private static TextMessage text(String body) {
        return new TextMessage(body, null, null, null, null, null, null);
    }
}
