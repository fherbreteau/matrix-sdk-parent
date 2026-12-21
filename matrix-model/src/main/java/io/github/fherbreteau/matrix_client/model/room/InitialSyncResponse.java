package io.github.fherbreteau.matrix_client.model.room;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.BasicEvent;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;

/**
 * Response containing a room's current state and recent messages from the initial-sync endpoint.
 * <p>
 * The endpoint can provide a preview of a viewable room the user has not joined; it is not a replacement for
 * synchronization with {@code /sync}.
 *
 * @param accountData private account-data events associated with the room
 * @param membership  the requesting user's membership in the room, when applicable
 * @param messages    a page containing recent room events and pagination tokens
 * @param roomId      identifier of the room described by this response
 * @param state       room state returned for the requester, including the state at the time they left when applicable
 * @param visibility  visibility of the room in the public room directory
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidinitialsync GET
 *       /_matrix/client/v3/rooms/{roomId}/initialSync
 */
public record InitialSyncResponse(List<BasicEvent> accountData, Membership membership, PaginationChunk messages,
        RoomId roomId, List<ClientEvent> state, Visibility visibility) {
    /** Creates a InitialSyncResponse value. */
    public InitialSyncResponse {
        accountData = ModelValues.immutableValue(accountData);
        state = ModelValues.immutableValue(state);
    }

    /**
     * A page of room events and tokens for retrieving adjacent events.
     *
     * @param chunk recent events in the page returned by the initial-sync endpoint
     * @param end   token for retrieving later events from {@code /rooms/{roomId}/messages}
     * @param start token for retrieving earlier events, or {@code null} when no earlier events are available
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidinitialsync_response-200_paginationchunk
     *       GET /_matrix/client/v3/rooms/{roomId}/initialSync PaginationChunk
     */
    record PaginationChunk(List<ClientEvent> chunk, String end, String start) {
        public PaginationChunk {
            chunk = ModelValues.immutableValue(chunk);
        }

    }
}
