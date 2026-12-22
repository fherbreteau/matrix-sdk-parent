package io.github.fherbreteau.matrix_client.model.room.directory;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;

/**
 * Request body of the search in the published room directory of a server.
 *
 * @param filter               the filter applied to the results; {@code null} for none
 * @param includeAllNetworks   whether the rooms of every network bridged by the application services of the homeserver
 *                                 are included; {@code null} for the specification default, {@code false}
 * @param limit                the maximum number of rooms to return; {@code null} for the server default
 * @param since                the pagination token returned by a previous request, which selects the next or previous
 *                                 page; {@code null} for the first page
 * @param thirdPartyInstanceId the {@code instance_id} of the third-party network to search; only allowed when
 *                                 {@code includeAllNetworks} is not {@code true}. {@code null} for the Matrix rooms
 *                                 only.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3publicrooms POST
 *       /_matrix/client/v3/publicRooms
 */
public record PublicRoomsRequest(Filter filter, Boolean includeAllNetworks, Integer limit, String since,
        String thirdPartyInstanceId) {

    /**
     * Filter applied when searching the published room directory of a server.
     *
     * @param genericSearchTerm text to look for in the room name, topic and canonical alias; {@code null} for no text
     *                              filter
     * @param roomTypes         room types to include, where a {@code null} element stands for rooms without a type;
     *                              {@code null} or empty to include every type
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3publicrooms_request_filter publicRooms
     *       Filter
     */
    public record Filter(String genericSearchTerm, List<String> roomTypes) {
        /** Creates a Filter value. */
        public Filter {
            roomTypes = ModelValues.immutableValue(roomTypes);
        }

    }
}
