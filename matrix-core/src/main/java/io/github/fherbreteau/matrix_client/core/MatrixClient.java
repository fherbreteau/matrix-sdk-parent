package io.github.fherbreteau.matrix_client.core;

import java.beans.Visibility;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.room.membership.Invite3pid;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.room.Preset;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsRequest;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsResponse;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse.RoomSummary;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.discovery.PolicyServerInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerSupportInformation;
import io.github.fherbreteau.matrix_client.model.events.StateEvent;
import io.github.fherbreteau.matrix_client.model.events.state.room.Create;
import io.github.fherbreteau.matrix_client.model.events.state.room.PowerLevels;

public interface MatrixClient {

    ServerDiscoveryInformation getServerDiscoveryInformation();

    ServerSupportInformation getServerSupportInformation();

    PolicyServerInformation getPolicyServer();

    VersionsResponse getVersions();

    CapabilitiesResponse getCapabilities();

    LoginFlowsResponse getLegacyLogins();

    AuthMetadataResponse getAuthMetadata();

    UserManagement userManagement();

    Synchronizer syncClient();

    RoomManagement createRoom(Create creationContent, List<StateEvent> initialState, List<UserId> invite,
            List<Invite3pid> invite3pid, boolean isDirect, String name, PowerLevels powerLevelContentOverride,
            Preset preset, String roomAliasName, String roomVersion, String topic, Visibility visibility);

    RoomManagement getRoomById(RoomId roomId);

    RoomManagement getRoomByAlias(RoomAlias roomAlias);

    List<RoomManagement> getJoinedRooms();

    PublicRoomsResponse getPublicRooms(int limit, String server, String since);

    PublicRoomsResponse findPublicRooms(PublicRoomsRequest.Filter filter, boolean includeAllNetwork, int limit,
            String server, String since, String thirdPartyInstanceId);

    RoomSummary getRoomSummary(RoomIdOrAlias roomIdOrAlias, List<String> via);

    default RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, List<String> via) {
        return joinRoom(roomIdOrAlias, (String) null, via);
    }

    default RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, String reason, List<String> via) {
        return joinRoom(roomIdOrAlias, reason, null, via);
    }

    default RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, ThirdPartySigned thirdPartySigned, List<String> via) {
        return joinRoom(roomIdOrAlias, null, thirdPartySigned, via);
    }

    RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, String reason, ThirdPartySigned thirdPartySigned,
            List<String> via);

    default RoomManagement knockRoom(RoomIdOrAlias roomIdOrAlias, List<String> via) {
        return knockRoom(roomIdOrAlias, (String) null, via);
    }

    default RoomManagement knockRoom(RoomIdOrAlias roomIdOrAlias, ThirdPartySigned thirdPartySigned, List<String> via) {
        return knockRoom(roomIdOrAlias, null, thirdPartySigned, via);
    }

    default RoomManagement knockRoom(RoomIdOrAlias roomIdOrAlias, String reason, List<String> via) {
        return knockRoom(roomIdOrAlias, reason, null, via);
    }

    RoomManagement knockRoom(RoomIdOrAlias roomIdOrAlias, String reason, ThirdPartySigned thirdPartySigned,
            List<String> via);
}