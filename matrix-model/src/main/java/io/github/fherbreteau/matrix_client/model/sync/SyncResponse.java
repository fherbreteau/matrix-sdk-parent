package io.github.fherbreteau.matrix_client.model.sync;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.EventId;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.events.BasicEvent;
import io.github.fherbreteau.matrix_client.model.events.ClientEventWithoutRoomId;
import io.github.fherbreteau.matrix_client.model.events.PresenceEvent;
import io.github.fherbreteau.matrix_client.model.events.StrippedStateEvent;
import io.github.fherbreteau.matrix_client.model.events.ToDeviceEvent;

/**
 * Changes since the previous synchronization, returned by {@code /sync}: room events, state, account data, presence and
 * end-to-end encryption data.
 * <p>
 * The {@code nextBatch} token is passed as {@code since} to the next {@code /sync} call to only receive what changed
 * after this response.
 *
 * @param accountData                  the global account data of the user that changed
 * @param deviceLists                  the users whose device lists changed, for end-to-end encryption
 * @param deviceOneTimeKeysCount       the number of unclaimed one-time keys of the current device, by key algorithm
 * @param deviceUnusedFallbackKeyTypes the algorithms of the fallback keys of the current device that were not used yet;
 *                                         {@code null} if the server does not send it
 * @param nextBatch                    the token to pass as {@code since} to the next {@code /sync} call; never
 *                                         {@code null}
 * @param presence                     the presence updates of other users
 * @param rooms                        the updates of the rooms the user is invited to, has joined, has knocked on or
 *                                         has left
 * @param toDevice                     the send-to-device messages for the current device
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync GET /_matrix/client/v3/sync
 * @spec https://spec.matrix.org/v1.19/client-server-api/#extensions-to-sync Extensions to /sync
 */
public record SyncResponse(AccountData accountData, DeviceLists deviceLists,
        Map<KeyAlgorithm, Integer> deviceOneTimeKeysCount, List<KeyAlgorithm> deviceUnusedFallbackKeyTypes,
        String nextBatch, Presence presence, Rooms rooms, ToDevice toDevice) {

    /**
     * Creates a synchronization response.
     *
     * @param accountData                  the global account data of the user that changed
     * @param deviceLists                  the users whose device lists changed
     * @param deviceOneTimeKeysCount       the number of unclaimed one-time keys of the current device
     * @param deviceUnusedFallbackKeyTypes the unused fallback key algorithms
     * @param nextBatch                    the token to pass as {@code since} to the next {@code /sync} call
     * @param presence                     the presence updates of other users
     * @param rooms                        the updates of the rooms
     * @param toDevice                     the send-to-device messages for the current device
     * @throws NullPointerException if {@code nextBatch} is {@code null}
     */
    public SyncResponse {
        deviceOneTimeKeysCount = ModelValues.immutableValue(deviceOneTimeKeysCount);
        deviceUnusedFallbackKeyTypes = ModelValues.immutableValue(deviceUnusedFallbackKeyTypes);

        requireNonNull(nextBatch);
    }

    /**
     * Account data events, either global or attached to a room.
     *
     * @param events the account data events
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_account-data Account
     *       Data
     */
    public record AccountData(List<BasicEvent> events) {
        /** Creates a AccountData value. */
        public AccountData {
            events = ModelValues.immutableValue(events);
        }

    }

    /**
     * Users whose device lists changed, for end-to-end encryption.
     *
     * @param changed the users who share an encrypted room with the current user and whose devices or cross-signing
     *                    keys changed since the previous sync, or who started sharing such a room; {@code null} if none
     * @param left    the users who no longer share an encrypted room with the current user; {@code null} if none
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#extensions-to-sync Extensions to /sync
     */
    public record DeviceLists(List<UserId> changed, List<UserId> left) {
        /** Creates a DeviceLists value. */
        public DeviceLists {
            changed = ModelValues.immutableValue(changed);
            left = ModelValues.immutableValue(left);
        }

    }

    /**
     * Presence updates of other users.
     *
     * @param events the {@code m.presence} events
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_presence Presence
     */
    public record Presence(List<PresenceEvent> events) {
        /** Creates a Presence value. */
        public Presence {
            events = ModelValues.immutableValue(events);
        }

    }

    /**
     * Updates of the rooms of the user, grouped by the membership of the user in each room.
     *
     * @param invite the rooms the user is invited to
     * @param join   the rooms the user has joined
     * @param knock  the rooms the user has knocked on
     * @param leave  the rooms the user has left or been banned from
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_rooms Rooms
     */
    public record Rooms(Map<RoomId, InvitedRoom> invite, Map<RoomId, JoinedRoom> join, Map<RoomId, KnockedRoom> knock,
            Map<RoomId, LeftRoom> leave) {
        /** Creates a Rooms value. */
        public Rooms {
            invite = ModelValues.immutableValue(invite);
            join = ModelValues.immutableValue(join);
            knock = ModelValues.immutableValue(knock);
            leave = ModelValues.immutableValue(leave);
        }

    }

    /**
     * Room the user is invited to.
     *
     * @param inviteState the stripped state of the room, to display the invite before joining
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_invited-room Invited
     *       Room
     */
    public record InvitedRoom(InviteState inviteState) {
    }

    /**
     * Stripped state of a room the user is invited to.
     *
     * @param events the stripped state events
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_invitestate
     *       InviteState
     */
    public record InviteState(List<StrippedStateEvent> events) {
        /** Creates a InviteState value. */
        public InviteState {
            events = ModelValues.immutableValue(events);
        }

    }

    /**
     * Room the user has joined.
     * <p>
     * Exactly one of {@code state} and {@code stateAfter} is set, depending on the {@code use_state_after} parameter of
     * the request and on its support by the server.
     *
     * @param accountData               the account data of the user for this room
     * @param ephemeral                 the ephemeral events of the room, such as typing notifications and receipts
     * @param state                     the state changes up to the start of the timeline; {@code null} when the server
     *                                      returned {@code stateAfter}
     * @param stateAfter                the state changes up to the end of the timeline, returned when
     *                                      {@code use_state_after} was requested and is supported by the server;
     *                                      {@code null} otherwise. Added in Matrix v1.16.
     * @param roomSummary               the information needed to compute the display name of the room
     * @param timeline                  the timeline of the room
     * @param unreadNotifications       the unread notification counts of the main timeline, or of the whole room when
     *                                      thread notifications are not requested
     * @param unreadThreadNotifications the unread notification counts of each thread, keyed by the ID of the thread
     *                                      root event; only present when requested by the filter
     * @matrix.changed v1.16 Adds the state_after property.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_joined-room Joined
     *       Room
     */
    public record JoinedRoom(AccountData accountData, Ephemeral ephemeral, State state, State stateAfter,
            RoomSummary roomSummary, Timeline timeline, UnreadNotificationCounts unreadNotifications,
            Map<EventId, ThreadNotificationCounts> unreadThreadNotifications) {
        /** Creates a JoinedRoom value. */
        public JoinedRoom {
            unreadThreadNotifications = ModelValues.immutableValue(unreadThreadNotifications);
        }

    }

    /**
     * Ephemeral events of a room, which are not stored in the room history.
     *
     * @param events the ephemeral events
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_ephemeral Ephemeral
     */
    public record Ephemeral(List<BasicEvent> events) {
        /** Creates a Ephemeral value. */
        public Ephemeral {
            events = ModelValues.immutableValue(events);
        }

    }

    /**
     * State events of a room.
     *
     * @param events the state events
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_state State
     */
    public record State(List<ClientEventWithoutRoomId> events) {
        /** Creates a State value. */
        public State {
            events = ModelValues.immutableValue(events);
        }

    }

    /**
     * Information needed to compute the display name of a room.
     *
     * @param heroes             the users to use to name the room when it has no name nor canonical alias
     *                               ({@code m.heroes})
     * @param invitedMemberCount the number of users invited to the room ({@code m.invited_member_count})
     * @param joinedMemberCount  the number of users joined to the room ({@code m.joined_member_count})
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_roomsummary
     *       RoomSummary
     */
    public record RoomSummary(List<UserId> heroes, Integer invitedMemberCount, Integer joinedMemberCount) {
        /** Creates a RoomSummary value. */
        public RoomSummary {
            heroes = ModelValues.immutableValue(heroes);
        }

    }

    /**
     * Timeline of a room: the most recent events, possibly preceded by a gap.
     *
     * @param events    the events of the timeline, in chronological order
     * @param limited   whether the timeline was truncated because more events were sent since the previous sync
     * @param prevBatch the token to paginate backwards from the start of this timeline with
     *                      {@code GET /rooms/{roomId}/messages}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_timeline Timeline
     */
    public record Timeline(List<ClientEventWithoutRoomId> events, Boolean limited, String prevBatch) {
        /** Creates a Timeline value. */
        public Timeline {
            events = ModelValues.immutableValue(events);
        }

    }

    /**
     * Unread notification counts of a room.
     *
     * @param highlightCount    the number of unread notifications with the highlight flag set
     * @param notificationCount the total number of unread notifications
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_unread-notification-counts
     *       Unread Notification Counts
     */
    public record UnreadNotificationCounts(Integer highlightCount, Integer notificationCount) {
    }

    /**
     * Unread notification counts of a thread.
     *
     * @param highlightCount    the number of unread notifications with the highlight flag set
     * @param notificationCount the total number of unread notifications
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_threadnotificationcounts
     *       ThreadNotificationCounts
     */
    public record ThreadNotificationCounts(Integer highlightCount, Integer notificationCount) {
    }

    /**
     * Room the user has knocked on.
     *
     * @param knockState the stripped state of the room
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_knocked-room Knocked
     *       Room
     */
    public record KnockedRoom(KnockState knockState) {
    }

    /**
     * Stripped state of a room the user has knocked on.
     *
     * @param events the stripped state events
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_knockstate KnockState
     */
    public record KnockState(List<StrippedStateEvent> events) {
        /** Creates a KnockState value. */
        public KnockState {
            events = ModelValues.immutableValue(events);
        }

    }

    /**
     * Room the user has left or been banned from.
     * <p>
     * Exactly one of {@code state} and {@code stateAfter} is set, as for {@link JoinedRoom}.
     *
     * @param accountData the account data of the user for this room
     * @param state       the state changes up to the start of the timeline; {@code null} when the server returned
     *                        {@code stateAfter}
     * @param stateAfter  the state changes up to the end of the timeline, returned when {@code use_state_after} was
     *                        requested and is supported by the server; {@code null} otherwise. Added in Matrix v1.16.
     * @param timeline    the timeline of the room up to the point where the user left
     * @matrix.changed v1.16 Adds the state_after property.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_left-room Left Room
     */
    public record LeftRoom(AccountData accountData, State state, State stateAfter, Timeline timeline) {
    }

    /**
     * Send-to-device messages for the current device.
     *
     * @param events the to-device events
     * @spec https://spec.matrix.org/v1.19/client-server-api/#extensions-to-sync Extensions to /sync
     */
    public record ToDevice(List<ToDeviceEvent> events) {
        /** Creates a ToDevice value. */
        public ToDevice {
            events = ModelValues.immutableValue(events);
        }

    }
}
