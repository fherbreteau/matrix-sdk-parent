package io.github.fherbreteau.matrix_client.model.filter;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.RoomId;

import java.util.List;

/**
 * Filter that selects which events the homeserver returns, uploaded once and then referenced by its ID in {@code /sync}
 * requests.
 * <p>
 * For every list component, {@code null} means "no restriction", which is different from an empty list.
 *
 * @param accountData the global account data events to include
 * @param eventFields dot-separated paths of the event fields to return, for example {@code content.body}; {@code null}
 *                        to return all fields. The server may return more fields than requested.
 * @param eventFormat the format of the returned events; {@code null} for the server default, {@link EventFormat#CLIENT}
 * @param presence    the presence events to include
 * @param room        the filters applied to room data
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridfilter_request_filter Filter
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridfilter POST
 *       /_matrix/client/v3/user/{userId}/filter
 */
public record Filter(EventFilter accountData, List<String> eventFields, EventFormat eventFormat, EventFilter presence,
        RoomFilter room) {
    /** Creates a Filter value. */
    public Filter {
        eventFields = ModelValues.immutableValue(eventFields);
    }

    /**
     * Filter on events that are not attached to a room, such as presence and global account data.
     * <p>
     * In {@code types} and {@code notTypes}, {@code *} matches any sequence of characters.
     *
     * @param limit      the maximum number of events to return, greater than 0. The server applies its own default and
     *                       maximum.
     * @param notSenders the senders to exclude, even if listed in {@code senders}; {@code null} to exclude none
     * @param notTypes   the event types to exclude, even if listed in {@code types}; {@code null} to exclude none
     * @param senders    the senders to include; {@code null} to include all
     * @param types      the event types to include; {@code null} to include all
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridfilter_request_eventfilter
     *       EventFilter
     */
    public record EventFilter(Integer limit, List<UserId> notSenders, List<String> notTypes, List<UserId> senders,
            List<String> types) {
        /** Creates a EventFilter value. */
        public EventFilter {
            notSenders = ModelValues.immutableValue(notSenders);
            notTypes = ModelValues.immutableValue(notTypes);
            senders = ModelValues.immutableValue(senders);
            types = ModelValues.immutableValue(types);
        }

    }

    /**
     * Format of the events returned by the homeserver.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridfilter_request_filter Filter
     */
    public enum EventFormat implements ProtocolEnumValue {
        /** Format suitable for clients ({@code client}); the default. */
        CLIENT("client"),
        /** Raw event as received over federation ({@code federation}). */
        FEDERATION("federation");

        private final String wireValue;

        EventFormat(String wireValue) {
            this.wireValue = wireValue;
        }

        /**
         * Returns the exact protocol token.
         *
         * @return the protocol token
         */
        @Override
        public String wireValue() {
            return wireValue;
        }

    }

    /**
     * Filters applied to the data of rooms.
     * <p>
     * {@code rooms} and {@code notRooms} are applied before the filters on {@code ephemeral}, {@code state},
     * {@code timeline} and {@code accountData}.
     *
     * @param accountData  the per-room account data events to include
     * @param ephemeral    the ephemeral events to include, such as typing notifications and receipts
     * @param includeLeave whether rooms the user has left are included; {@code null} for the specification default,
     *                         {@code false}
     * @param notRooms     the rooms to exclude, even if listed in {@code rooms}; {@code null} to exclude none
     * @param rooms        the rooms to include; {@code null} to include all
     * @param state        the state events to include
     * @param timeline     the timeline events to include
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridfilter_request_roomfilter
     *       RoomFilter
     */
    public record RoomFilter(RoomEventFilter accountData, RoomEventFilter ephemeral, Boolean includeLeave,
            List<RoomId> notRooms, List<RoomId> rooms, RoomEventFilter state, RoomEventFilter timeline) {
        /** Creates a RoomFilter value. */
        public RoomFilter {
            notRooms = ModelValues.immutableValue(notRooms);
            rooms = ModelValues.immutableValue(rooms);
        }

    }

    /**
     * Filter on room events, used for the state, timeline, ephemeral and account data parts of a room.
     * <p>
     * In {@code types} and {@code notTypes}, {@code *} matches any sequence of characters.
     *
     * @param containsUrl               {@code true} to only include events whose content has a {@code url} key,
     *                                      {@code false} to exclude them, {@code null} to disable this filter
     * @param includeRedundantMembers   whether membership events already sent to the client are sent again; only
     *                                      meaningful when {@code lazyLoadMembers} is {@code true}
     * @param lazyLoadMembers           whether membership events are lazy-loaded, sending only the members needed to
     *                                      display the returned events
     * @param limit                     the maximum number of events to return, greater than 0
     * @param notRooms                  the rooms to exclude, even if listed in {@code rooms}; {@code null} to exclude
     *                                      none
     * @param notSenders                the senders to exclude, even if listed in {@code senders}; {@code null} to
     *                                      exclude none
     * @param notTypes                  the event types to exclude, even if listed in {@code types}; {@code null} to
     *                                      exclude none
     * @param rooms                     the rooms to include; {@code null} to include all
     * @param senders                   the senders to include; {@code null} to include all
     * @param types                     the event types to include; {@code null} to include all
     * @param unreadThreadNotifications whether notification counts are also computed per thread; only applies to
     *                                      {@code /sync}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridfilter_request_roomeventfilter
     *       RoomEventFilter
     * @spec https://spec.matrix.org/v1.19/client-server-api/#lazy-loading-room-members Lazy-loading room members
     */
    public record RoomEventFilter(Boolean containsUrl, Boolean includeRedundantMembers, Boolean lazyLoadMembers,
            Integer limit, List<RoomId> notRooms, List<UserId> notSenders, List<String> notTypes, List<RoomId> rooms,
            List<UserId> senders, List<String> types, Boolean unreadThreadNotifications) {
        /** Creates a RoomEventFilter value. */
        public RoomEventFilter {
            notRooms = ModelValues.immutableValue(notRooms);
            notSenders = ModelValues.immutableValue(notSenders);
            notTypes = ModelValues.immutableValue(notTypes);
            rooms = ModelValues.immutableValue(rooms);
            senders = ModelValues.immutableValue(senders);
            types = ModelValues.immutableValue(types);
        }

    }
}