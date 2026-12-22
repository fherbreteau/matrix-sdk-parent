package io.github.fherbreteau.matrix_client.model.search;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.filter.Filter;

/**
 * Request body of a server-side search in the rooms of the user.
 *
 * @param searchCategories the categories to search in and their criteria; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search POST /_matrix/client/v3/search
 */
public record SearchRequest(Categories searchCategories) {

    /**
     * Creates a search request.
     *
     * @param searchCategories the categories to search in and their criteria
     * @throws NullPointerException if {@code searchCategories} is {@code null}
     */
    public SearchRequest {
        requireNonNull(searchCategories);
    }

    /**
     * Categories to search in, with their criteria.
     *
     * @param roomEvents the criteria of the search in room events; {@code null} to not search room events
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_request_categories POST
     *       /_matrix/client/v3/search categories
     */
    public record Categories(RoomEventsCriteria roomEvents) {
    }

    /**
     * Criteria of a search in room events.
     *
     * @param eventContext the context to return around each result; {@code null} for no context
     * @param filter       the filter applied to the searched events; {@code null} for none
     * @param groupings    the keys used to partition the results; {@code null} for no grouping
     * @param includeState whether the current state of each room of the results is returned; {@code null} if absent
     * @param keys         the event keys to search in; {@code null} for all of them
     * @param orderBy      the order of the results; {@code null} for the specification default, {@link Ordering#RANK}
     * @param searchTerm   the text to search for; never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_request_room-events-criteria
     *       search Room Events Criteria
     */
    public record RoomEventsCriteria(IncludeEventContext eventContext, Filter.RoomEventFilter filter,
            Groupings groupings, Boolean includeState, List<SearchKey> keys, Ordering orderBy, String searchTerm) {

        /**
         * Creates the criteria of a search in room events.
         *
         * @param eventContext the context to return around each result
         * @param filter       the filter applied to the searched events
         * @param groupings    the keys used to partition the results
         * @param includeState whether the current state of each room is returned
         * @param keys         the event keys to search in
         * @param orderBy      the order of the results
         * @param searchTerm   the text to search for
         * @throws NullPointerException if {@code searchTerm} is {@code null}
         */
        public RoomEventsCriteria {
            keys = ModelValues.immutableValue(keys);

            requireNonNull(searchTerm);
        }
    }

    /**
     * Event key searched by a room events search.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search POST /_matrix/client/v3/search
     */
    public enum SearchKey implements ProtocolEnumValue {
        /** The {@code body} key of the event content ({@code content.body}). */
        CONTENT_BODY("content.body"),
        /** The {@code name} key of the event content ({@code content.name}). */
        CONTENT_NAME("content.name"),
        /** The {@code topic} key of the event content ({@code content.topic}). */
        CONTENT_TOPIC("content.topic");

        private final String wireValue;

        SearchKey(String wireValue) {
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
     * Order of the results of a room events search.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search POST /_matrix/client/v3/search
     */
    public enum Ordering implements ProtocolEnumValue {
        /** Most recent events first ({@code recent}). */
        RECENT("recent"),
        /** Best matching events first ({@code rank}). */
        RANK("rank");

        private final String wireValue;

        Ordering(String wireValue) {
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
     * Context to return around each result of a room events search.
     *
     * @param afterLimit     the number of events to return after each result; {@code null} for the specification
     *                           default, 5
     * @param beforeLimit    the number of events to return before each result; {@code null} for the specification
     *                           default, 5
     * @param includeProfile whether the historic profile of the senders of the returned events is included;
     *                           {@code null} for the specification default, {@code false}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_request_include-event-context
     *       search Include Event Context
     */
    public record IncludeEventContext(Integer afterLimit, Integer beforeLimit, Boolean includeProfile) {
    }

    /**
     * Keys used to partition the results of a room events search.
     *
     * @param groupBy the groups to request; {@code null} for none
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_request_groupings POST
     *       /_matrix/client/v3/search groupings
     */
    public record Groupings(List<Group> groupBy) {
        /** Creates a Groupings value. */
        public Groupings {
            groupBy = ModelValues.immutableValue(groupBy);
        }

    }

    /**
     * Group requested for the results of a room events search.
     *
     * @param key the key that defines the group; {@code null} if absent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search_request_group search Group
     */
    public record Group(GroupKey key) {
    }

    /**
     * Key that defines a group of search results.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search POST /_matrix/client/v3/search
     */
    public enum GroupKey implements ProtocolEnumValue {
        /** Results grouped by room ({@code room_id}). */
        ROOM_ID("room_id"),
        /** Results grouped by sender ({@code sender}). */
        SENDER("sender");

        private final String wireValue;

        GroupKey(String wireValue) {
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
}
