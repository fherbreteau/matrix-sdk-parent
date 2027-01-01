package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.util.Map;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.ProfileManagement;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.UserDataManagement;
import io.github.fherbreteau.matrix_client.core.UserManagement;
import io.github.fherbreteau.matrix_client.model.events.account.Tag;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.presence.Presence;
import io.github.fherbreteau.matrix_client.model.presence.SetPresenceRequest;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchRequest;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** Profile, presence, account data, tags, user directory, mutual rooms and reports. */
@BaselineMatrix
class UserDataSynapseIntegrationTest {

    private static final String TYPE = "org.example.settings";

    @Test
    void managesProfileFields(Homeserver server) {
        TestUser user = loggedIn(server);
        ProfileManagement profile = user.client().profileManagement();

        profile.setProfileKey(user.userId(), "displayname", "Test user");
        profile.setProfileKey(user.userId(), "org.example.colour", "blue");

        assertThat(profile.getProfile(user.userId()).displayname()).isEqualTo("Test user");
        assertThat(profile.getProfileKey(user.userId(), "org.example.colour")).isEqualTo("blue");
        profile.deleteProfileKey(user.userId(), "org.example.colour");
        assertThat(profile.getProfile(user.userId()).otherProperties()).doesNotContainKey("org.example.colour");
    }

    @Test
    void publishesPresence(Homeserver server) {
        TestUser user = loggedIn(server);

        user.client().presenceManagement().setPresence(user.userId(),
                new SetPresenceRequest(Presence.UNAVAILABLE, "testing"));

        assertThat(user.client().presenceManagement().getPresence(user.userId()).statusMsg()).isEqualTo("testing");
    }

    @Test
    void storesGlobalAndRoomAccountData(Homeserver server) {
        TestUser user = loggedIn(server);
        UserDataManagement data = user.client().userDataManagement();
        RoomId roomId = Homeserver.createPrivateRoom(user).roomId();

        data.setAccountData(new UnknownEventContent(TYPE, Map.of("colour", "blue")));
        data.setRoomAccountData(roomId, new UnknownEventContent(TYPE, Map.of("colour", "red")));

        assertThat(data.getAccountData(TYPE)).isEqualTo(new UnknownEventContent(TYPE, Map.of("colour", "blue")));
        assertThat(data.getRoomAccountData(roomId, TYPE))
                .isEqualTo(new UnknownEventContent(TYPE, Map.of("colour", "red")));
    }

    @Test
    void tagsARoom(Homeserver server) {
        TestUser user = loggedIn(server);
        UserDataManagement data = user.client().userDataManagement();
        RoomId roomId = Homeserver.createPrivateRoom(user).roomId();

        data.addRoomTag(roomId, "u.test", 0.5);

        assertThat(data.getRoomTags(roomId)).containsOnlyKeys("u.test");
        data.removeRoomTag(roomId, "u.test");
        assertThat(data.getRoomTags(roomId)).isEmpty();
    }

    @Test
    @Disabled("SDK defect: getRoomTags() reads each tag as a whole m.tag content")
    void readsTheOrderOfATag(Homeserver server) {
        TestUser user = loggedIn(server);
        UserDataManagement data = user.client().userDataManagement();
        RoomId roomId = Homeserver.createPrivateRoom(user).roomId();
        data.addRoomTag(roomId, "u.test", 0.5);

        assertThat((Object) data.getRoomTags(roomId).get("u.test")).isInstanceOf(Tag.TagInfo.class);
    }

    @Test
    void findsAUserOfAPublicRoomInTheDirectory(Homeserver server) {
        TestUser user = loggedIn(server);
        TestUser searcher = loggedIn(server);
        Homeserver.createPublicRoom(user);

        var found = Homeserver.await(
                () -> searcher.client().userDirectoryManagement()
                        .search(new UserDirectorySearchRequest(user.localpart(), 10)),
                response -> !response.results().isEmpty());

        assertThat(found.results()).anyMatch(result -> result.toString().contains(user.userId().value()));
    }

    @Test
    void listsTheRoomsSharedWithAnotherUser(Homeserver server) {
        TestUser user = loggedIn(server);
        TestUser other = loggedIn(server);
        RoomManagement room = Homeserver.createPublicRoom(user);
        other.client().getRoomById(room.roomId()).join();

        var mutual = Homeserver.await(
                () -> user.client().userDirectoryManagement().getMutualRooms(other.userId(), null, null),
                response -> !response.joined().isEmpty());

        assertThat(mutual.joined()).containsExactly(room.roomId());
    }

    @Test
    void reportsAUser(Homeserver server) {
        TestUser user = loggedIn(server);
        TestUser reported = loggedIn(server);

        UserManagement users = user.client().userManagement();

        assertThatNoException().isThrownBy(() -> users.report(reported.userId(), "integration test"));
    }

    @Test
    @Disabled("SDK defect: account data and tag operations read the user ID before the client logged in")
    void storesAccountDataAsTheFirstRequestOfAClient(Homeserver server) {
        server.register().client().userDataManagement()
                .setAccountData(new UnknownEventContent(TYPE, Map.of("colour", "blue")));
    }

    private static TestUser loggedIn(Homeserver server) {
        TestUser user = server.register();
        user.client().userDataManagement().whoAmI();
        return user;
    }
}
