package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.events.state.room.Name;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsRequest;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsResponse;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsResponse.PublishedRoomsChunk;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** Room creation, aliases and the published room directory. */
@BaselineMatrix
class RoomDirectorySynapseIntegrationTest {

    @Test
    void createsARoomAndManagesItsAliases(Homeserver server) {
        TestUser owner = server.register();
        String name = Homeserver.unique("name");
        RoomManagement room = owner.client().createRoom(new CreateRoomRequest(null, null, null, null, null, name, null,
                null, Homeserver.unique("first"), null, null, null));
        RoomAlias second = RoomAlias.of("#" + Homeserver.unique("second") + ":" + server.serverName());

        assertThat(room.getStateContent(Name.TYPE, "")).isInstanceOfSatisfying(Name.class,
                content -> assertThat(content.name()).isEqualTo(name));

        room.setAliasName(second);

        assertThat(room.getAliases()).hasSize(2).contains(second);
        assertThat(owner.client().getRoomByAlias(second).roomId()).isEqualTo(room.roomId());

        room.deleteAlias(second);

        assertThat(room.getAliases()).hasSize(1).doesNotContain(second);
        assertThat(owner.client().getRoomByAlias(second)).isNull();
    }

    @Test
    void readsTheRoomDirectory(Homeserver server) {
        TestUser owner = server.register();
        MatrixClient client = owner.client();
        String name = Homeserver.unique("unpublished");
        RoomManagement room = client.createRoom(
                new CreateRoomRequest(null, null, null, null, null, name, null, null, null, null, null, null));

        assertThat(room.getVisibility()).isEqualTo(Visibility.PRIVATE);
        // The default rules of the server let no user publish a room.
        assertThatExceptionOfType(ForbiddenMatrixException.class)
                .isThrownBy(() -> room.setVisibility(Visibility.PUBLIC));

        PublicRoomsRequest search = new PublicRoomsRequest(new PublicRoomsRequest.Filter(name, null), null, 10, null,
                null);
        // No room can be published: the estimate shows that the empty answers were decoded.
        PublicRoomsResponse found = client.findPublicRooms(null, search);
        assertThat(found.chunk()).isEmpty();
        assertThat(found.totalRoomCountEstimate()).isNotNull();
        PublicRoomsResponse listed = client.getPublicRooms(100, null, null);
        assertThat(listed.chunk()).extracting(PublishedRoomsChunk::roomId).doesNotContain(room.roomId());
        assertThat(listed.totalRoomCountEstimate()).isNotNull();
    }
}
