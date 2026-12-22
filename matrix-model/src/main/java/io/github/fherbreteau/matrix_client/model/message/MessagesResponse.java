package io.github.fherbreteau.matrix_client.model.message;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.events.ClientEvent;

/**
 * One page of the timeline of a room, returned when paginating its history.
 *
 * @param chunk the room events of this page, in reverse-chronological order when paginating backwards and in
 *                  chronological order when paginating forwards; never {@code null}, empty when there are no more
 *                  events in that direction
 * @param end   the token to pass as {@code from} to fetch the next page in the same direction; {@code null} when there
 *                  are no more events to fetch
 * @param start the token of the start of {@code chunk}, which is the {@code from} value of the request; never
 *                  {@code null}
 * @param state the state events needed to display {@code chunk}, for example the membership events of the senders when
 *                  lazy-loading members; {@code null} or empty when none is needed
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidmessages GET
 *       /_matrix/client/v3/rooms/{roomId}/messages
 */
public record MessagesResponse(List<ClientEvent> chunk, String end, String start, List<ClientEvent> state) {

    /**
     * Creates a page of the timeline of a room.
     *
     * @param chunk the room events of this page
     * @param end   the token to fetch the next page
     * @param start the token of the start of {@code chunk}
     * @param state the state events needed to display {@code chunk}
     * @throws NullPointerException if {@code chunk} or {@code start} is {@code null}
     */
    public MessagesResponse {
        chunk = ModelValues.immutableValue(chunk);
        state = ModelValues.immutableValue(state);

        requireNonNull(chunk);
        requireNonNull(start);
    }
}
