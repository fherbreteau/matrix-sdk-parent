package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MessageSearchManagement;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;
import io.github.fherbreteau.matrix_client.model.events.message.Reaction;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;
import io.github.fherbreteau.matrix_client.model.events.space.SpaceChild;
import io.github.fherbreteau.matrix_client.model.events.state.room.Create;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.Preset;
import io.github.fherbreteau.matrix_client.model.search.SearchRequest;
import io.github.fherbreteau.matrix_client.model.search.SearchResponse;
import io.github.fherbreteau.matrix_client.model.space.SpaceHierarchyResponse;
import io.github.fherbreteau.matrix_client.model.space.SpaceHierarchyResponse.SpaceHierarchyRoomsChunk;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** Message search, relations between events, threads and spaces. */
@BaselineMatrix
class SearchAndRelationsSynapseIntegrationTest {

    @Test
    void findsAMessageByItsText(Homeserver server) {
        TestUser user = server.register();
        RoomManagement room = Homeserver.createPrivateRoom(user);
        String word = Homeserver.unique("needle");
        EventId sent = send(room, message("a " + word + " in a haystack", null));
        SearchRequest request = new SearchRequest(new SearchRequest.Categories(
                new SearchRequest.RoomEventsCriteria(null, null, null, null, null, null, word)));
        MessageSearchManagement search = user.client().messageSearchManagement();

        SearchResponse found = Homeserver.await(() -> search.search(request, null),
                response -> !response.searchCategories().roomEvents().results().isEmpty());

        assertThat(found.searchCategories().roomEvents().results()).extracting(result -> result.result().eventId())
                .containsExactly(sent);
    }

    @Test
    void readsTheRelationsOfAnEventAndTheThreadsOfARoom(Homeserver server) {
        TestUser user = server.register();
        RoomManagement room = Homeserver.createPrivateRoom(user);
        EventId root = send(room, message("root", null));
        EventId reply = send(room, message("reply", new RelatesTo(root, null, null, null, RelatesTo.THREAD, Map.of())));
        EventId reaction = room.sendEvent(UUID.randomUUID().toString(),
                new Reaction(new RelatesTo(root, null, "+1", null, RelatesTo.ANNOTATION, Map.of()), Map.of()));
        MessageSearchManagement search = user.client().messageSearchManagement();
        RoomId roomId = room.roomId();

        assertThat(search.getRelations(roomId, root, null, null, null, null, null).chunk())
                .extracting(ClientEvent::eventId).containsExactlyInAnyOrder(reply, reaction);
        assertThat(search.getRelations(roomId, root, RelatesTo.THREAD, null, null, null, null).chunk())
                .extracting(ClientEvent::eventId).containsExactly(reply);
        assertThat(search.getRelations(roomId, root, RelatesTo.ANNOTATION, Reaction.TYPE, null, null, null).chunk())
                .extracting(ClientEvent::eventId).containsExactly(reaction);
        assertThat(search.getThreads(roomId, null, null).chunk()).extracting(ClientEvent::eventId)
                .containsExactly(root);
    }

    @Test
    void listsTheRoomsOfASpace(Homeserver server) {
        TestUser user = server.register();
        Create spaceType = new Create(null, null, null, null, null, Create.SPACE_ROOM_TYPE, Map.of());
        RoomManagement space = user.client().createRoom(new CreateRoomRequest(spaceType, null, null, null, null, null,
                null, Preset.PRIVATE_CHAT, null, null, null, null));
        RoomManagement child = Homeserver.createPublicRoom(user);
        space.sendState(child.roomId().value(), new SpaceChild(null, null, List.of(server.serverName()), Map.of()));

        SpaceHierarchyResponse hierarchy = user.client().spaceManagement().getHierarchy(space.roomId(), null, null,
                null, null);

        assertThat(hierarchy.rooms()).extracting(SpaceHierarchyRoomsChunk::roomId).containsExactly(space.roomId(),
                child.roomId());
    }

    private static TextMessage message(String body, RelatesTo relation) {
        return new TextMessage(body, null, null, null, null, relation, TextMessage.MSGTYPE, Map.of());
    }

    private static EventId send(RoomManagement room, TextMessage message) {
        return room.sendMessage(UUID.randomUUID().toString(), message);
    }
}
