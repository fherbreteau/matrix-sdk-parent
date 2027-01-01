package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.Synchronizer;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.BasicEvent;
import io.github.fherbreteau.matrix_client.model.events.ClientEventWithoutRoomId;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.filter.Filter;
import io.github.fherbreteau.matrix_client.model.filter.Filter.RoomEventFilter;
import io.github.fherbreteau.matrix_client.model.filter.Filter.RoomFilter;
import io.github.fherbreteau.matrix_client.model.receipt.SetReadMarkersRequest;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;
import io.github.fherbreteau.matrix_client.model.typing.SetTypingRequest;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** Sync, filters and what users tell each other about their reading and typing. */
@BaselineMatrix
class SyncSynapseIntegrationTest {

    @Test
    void returnsWhatHappenedSinceThePreviousSync(Homeserver server) {
        TestUser user = loggedIn(server);
        RoomManagement room = Homeserver.createPrivateRoom(user);
        Synchronizer sync = user.client().syncClient();

        SyncResponse initial = sync.syncImmediate(null, null, null, null, null);
        EventId sent = send(room);
        SyncResponse incremental = sync.syncImmediate(null, null, null, initial.nextBatch(), null);

        assertThat(initial.rooms().join()).containsKey(room.roomId());
        assertThat(incremental.rooms().join().get(room.roomId()).timeline().events())
                .extracting(ClientEventWithoutRoomId::eventId).containsExactly(sent);
    }

    @Test
    void waitsAsynchronouslyForNewEvents(Homeserver server) {
        TestUser user = loggedIn(server);
        RoomManagement room = Homeserver.createPrivateRoom(user);
        Synchronizer sync = user.client().syncClient();
        String since = sync.syncImmediate(null, null, null, null, null).nextBatch();

        var pending = sync.sync(null, null, null, since, 30_000, null);
        EventId sent = send(room);

        assertThat(pending.join().rooms().join().get(room.roomId()).timeline().events())
                .extracting(ClientEventWithoutRoomId::eventId).contains(sent);
    }

    @Test
    void appliesARegisteredFilter(Homeserver server) {
        TestUser user = loggedIn(server);
        RoomManagement room = Homeserver.createPrivateRoom(user);
        EventId sent = send(room);
        RoomEventFilter messages = new RoomEventFilter(null, null, null, null, null, null, null, null, null,
                List.of("m.room.message"), null);
        Filter filter = new Filter(null, null, null, null,
                new RoomFilter(null, null, null, null, null, null, messages));
        Synchronizer sync = user.client().syncClient();

        String filterId = sync.registerFilter(filter);

        assertThat(sync.getFilter(filterId).room().timeline().types()).containsExactly("m.room.message");
        assertThat(sync.syncImmediate(filterId, null, null, null, null).rooms().join().get(room.roomId()).timeline()
                .events()).extracting(ClientEventWithoutRoomId::eventId).containsExactly(sent);
    }

    @Test
    @Disabled("SDK defect: events without the fields which an event_fields filter removes cannot be decoded")
    void decodesEventsReducedByAFilter(Homeserver server) {
        TestUser user = loggedIn(server);
        send(Homeserver.createPrivateRoom(user));
        Synchronizer sync = user.client().syncClient();
        String filterId = sync.registerFilter(new Filter(null, List.of("type", "content"), null, null, null));

        assertThat(sync.syncImmediate(filterId, null, null, null, null).rooms().join()).isNotEmpty();
    }

    @Test
    void sharesReceiptsMarkersAndTyping(Homeserver server) {
        TestUser writer = loggedIn(server);
        TestUser reader = loggedIn(server);
        RoomManagement room = Homeserver.createPublicRoom(writer);
        RoomId roomId = room.roomId();
        reader.client().getRoomById(roomId).join();
        EventId first = send(room);
        EventId second = send(room);
        String since = writer.client().syncClient().syncImmediate(null, null, null, null, null).nextBatch();

        reader.client().pushManagement().sendReceipt(roomId, "m.read", first, null);
        reader.client().pushManagement().setReadMarkers(roomId, new SetReadMarkersRequest(second, null, null));
        reader.client().pushManagement().setTyping(roomId, new SetTypingRequest(true, Duration.ofSeconds(30)));

        List<BasicEvent> seen = Homeserver.await(() -> ephemeral(writer, since, roomId),
                events -> events.stream().map(BasicEvent::type).toList().containsAll(List.of("m.receipt", "m.typing")));
        assertThat(seen).anyMatch(event -> event.content().toString().contains(first.value()))
                .anyMatch(event -> event.content().toString().contains(reader.userId().value()));
        assertThat(reader.client().syncClient().syncImmediate(null, null, null, null, null).rooms().join().get(roomId)
                .accountData().events()).filteredOn(event -> "m.fully_read".equals(event.type())).singleElement()
                .matches(event -> second.value().equals(event.content().get("event_id")));
    }

    @Test
    @Disabled("SDK defect: registerFilter() reads the user ID before the client logged in")
    void registersAFilterAsTheFirstRequestOfAClient(Homeserver server) {
        Filter filter = new Filter(null, List.of("type"), null, null, null);

        assertThat(server.register().client().syncClient().registerFilter(filter)).isNotBlank();
    }

    private static List<BasicEvent> ephemeral(TestUser user, String since, RoomId roomId) {
        SyncResponse response = user.client().syncClient().syncImmediate(null, null, null, since, null);
        var joined = response.rooms() == null ? null : response.rooms().join().get(roomId);
        return joined == null || joined.ephemeral() == null ? List.of() : joined.ephemeral().events();
    }

    private static EventId send(RoomManagement room) {
        return room.sendMessage(UUID.randomUUID().toString(),
                new TextMessage("hello", null, null, null, null, null, null));
    }

    private static TestUser loggedIn(Homeserver server) {
        TestUser user = server.register();
        user.client().userDataManagement().whoAmI();
        return user;
    }
}
