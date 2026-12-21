package io.github.fherbreteau.matrix_client.model.search;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;

/**
 * Results of a server-side search in the rooms of the user.
 *
 * @param searchCategories the results, by search category; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search POST /_matrix/client/v3/search
 */
public record SearchResponse(ResultCategories searchCategories) {

    /**
     * Creates search results.
     *
     * @param searchCategories the results, by search category
     * @throws NullPointerException if {@code searchCategories} is {@code null}
     */
    public SearchResponse {
        requireNonNull(searchCategories);
    }

    /**
     * Results of a search, by search category.
     *
     * @param roomEvents the results of the search in room events; {@code null} if that category was not searched
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_response-200_result-categories
     *       search Result Categories
     */
    public record ResultCategories(ResultRoomEvents roomEvents) {
    }

    /**
     * Results of a search in room events. Every component is optional in the specification: {@code null} means absent.
     *
     * @param count      an approximate count of the total number of results
     * @param groups     the requested groups, keyed by group key ({@code room_id} or {@code sender}) then by grouped
     *                       value (a room ID or a user ID)
     * @param highlights the words to highlight in the results, which may differ from the search terms because of
     *                       stemming
     * @param nextBatch  the token to pass as {@code next_batch} to fetch the next page; {@code null} on the last page
     * @param results    the results, in the requested order
     * @param state      the current state of each room of the results, when {@code include_state} was requested
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_response-200_result-room-events
     *       search Result Room Events
     */
    public record ResultRoomEvents(Integer count, Map<String, Map<String, GroupValue>> groups, List<String> highlights,
            String nextBatch, List<Result> results, Map<RoomId, List<ClientEvent>> state) {
        /** Creates a ResultRoomEvents value. */
        public ResultRoomEvents {
            groups = ModelValues.immutableValue(groups);
            highlights = ModelValues.immutableValue(highlights);
            results = ModelValues.immutableValue(results);
            state = ModelValues.immutableValue(state);
        }

    }

    /**
     * Result of a search in room events.
     *
     * @param context the context of the result, when requested; {@code null} otherwise
     * @param rank    how closely the result matches the search, higher being closer; {@code null} if absent
     * @param result  the event that matched; {@code null} if absent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_response-200_result POST
     *       /_matrix/client/v3/search result
     */
    public record Result(EventContext context, Double rank, ClientEvent result) {
    }

    /**
     * Context of a search result. Every component is optional in the specification: {@code null} means absent.
     *
     * @param end          the pagination token of the end of the context
     * @param eventsAfter  the events just after the result
     * @param eventsBefore the events just before the result
     * @param profileInfo  the historic profile of the senders of the returned events, keyed by user ID, when requested
     * @param start        the pagination token of the start of the context
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_response-200_event-context
     *       search Event Context
     */
    public record EventContext(String end, List<ClientEvent> eventsAfter, List<ClientEvent> eventsBefore,
            Map<UserId, UserProfile> profileInfo, String start) {
        /** Creates a EventContext value. */
        public EventContext {
            eventsAfter = ModelValues.immutableValue(eventsAfter);
            eventsBefore = ModelValues.immutableValue(eventsBefore);
            profileInfo = ModelValues.immutableValue(profileInfo);
        }

    }

    /**
     * Historic profile of the sender of an event returned in a search context.
     *
     * @param avatarUrl   the {@code mxc://} URI of the avatar of the user; {@code null} if none
     * @param displayname the display name of the user; {@code null} if none
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_response-200_user-profile POST
     *       /_matrix/client/v3/search user profile
     */
    public record UserProfile(URI avatarUrl, String displayname) {
    }

    /**
     * Results of a search that belong to one group value.
     *
     * @param nextBatch the token to fetch the next results of this group; {@code null} when there are no more
     * @param order     the key to order the groups; {@code null} if absent
     * @param results   the IDs of the results of this group; {@code null} if absent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_response-200_group-value POST
     *       /_matrix/client/v3/search group value
     */
    public record GroupValue(String nextBatch, Integer order, List<EventId> results) {
        /** Creates a GroupValue value. */
        public GroupValue {
            results = ModelValues.immutableValue(results);
        }

    }
}
