package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.List;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules;
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules.JoinRule;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.Preset;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** The membership of two users in a room. */
@BaselineMatrix
class RoomMembershipSynapseIntegrationTest {

    @Test
    void invitesJoinsLeavesAndForgets(Homeserver server) {
        TestUser owner = server.register();
        TestUser guest = server.register();
        RoomManagement room = Homeserver.createPrivateRoom(owner);

        room.invite(guest.userId(), "welcome");
        assertThat(members(room, Membership.INVITE)).containsExactly(guest.userId());

        RoomManagement joined = guest.client().getRoomById(room.roomId());
        joined.join("thanks");
        assertThat(guest.client().getJoinedRooms()).extracting(RoomManagement::roomId).containsExactly(room.roomId());

        joined.leave("bye");
        assertThat(guest.client().getJoinedRooms()).isEmpty();
        assertThat(members(room, Membership.LEAVE)).containsExactly(guest.userId());
        // A user who left still reads the room as it was then, until it is forgotten.
        assertThat(joined.getStates()).isNotEmpty();

        joined.forget();
        assertThatExceptionOfType(ForbiddenMatrixException.class).isThrownBy(joined::getStates);
    }

    @Test
    void kicksBansAndUnbans(Homeserver server) {
        TestUser owner = server.register();
        TestUser guest = server.register();
        String alias = Homeserver.unique("membership");
        RoomManagement room = owner.client().createRoom(new CreateRoomRequest(null, null, null, null, null, null, null,
                Preset.PUBLIC_CHAT, alias, null, null, null));
        RoomIdOrAlias byAlias = RoomIdOrAlias.of("#" + alias + ":" + server.serverName());

        RoomManagement joined = guest.client().joinRoom(byAlias, "hello", List.of(server.serverName()));
        assertThat(joined.roomId()).isEqualTo(room.roomId());
        assertThat(members(room, Membership.JOIN)).contains(guest.userId());

        room.kick(guest.userId(), "out");
        assertThat(guest.client().getJoinedRooms()).isEmpty();
        assertThat(members(room, Membership.LEAVE)).containsExactly(guest.userId());

        room.ban(guest.userId(), "never");
        assertThat(members(room, Membership.BAN)).containsExactly(guest.userId());
        assertThatExceptionOfType(ForbiddenMatrixException.class).isThrownBy(joined::join);

        room.unban(guest.userId(), "again");
        assertThat(members(room, Membership.BAN)).isEmpty();
        joined.join();
        assertThat(members(room, Membership.JOIN)).contains(guest.userId());
    }

    @Test
    void knocksOnARoom(Homeserver server) {
        TestUser owner = server.register();
        TestUser guest = server.register();
        RoomManagement room = Homeserver.createPrivateRoom(owner);
        RoomAlias alias = RoomAlias.of("#" + Homeserver.unique("knock") + ":" + server.serverName());
        room.setAliasName(alias);
        room.sendState("", new JoinRules(null, JoinRule.KNOCK, null));

        RoomManagement knocked = guest.client().knockRoom(RoomIdOrAlias.of(alias.value()), "knock knock", List.of());

        assertThat(knocked.roomId()).isEqualTo(room.roomId());
        assertThat(members(room, Membership.KNOCK)).containsExactly(guest.userId());
    }

    @Test
    @Disabled("SDK defect: RoomIdOrAlias refuses the room IDs without a server name of room version 12")
    void joinsARoomOfVersion12ByItsId(Homeserver server) {
        TestUser owner = server.register();
        TestUser guest = server.register();
        RoomManagement room = owner.client().createRoom(new CreateRoomRequest(null, null, null, null, null, null, null,
                Preset.PUBLIC_CHAT, null, "12", null, null));

        RoomManagement joined = guest.client().joinRoom(RoomIdOrAlias.of(room.roomId().value()), List.of());

        assertThat(joined.roomId()).isEqualTo(room.roomId());
    }

    private static List<UserId> members(RoomManagement room, Membership membership) {
        return room.getMembers(null, membership, null).stream().map(ClientEvent::stateKey).map(UserId::of).toList();
    }
}
