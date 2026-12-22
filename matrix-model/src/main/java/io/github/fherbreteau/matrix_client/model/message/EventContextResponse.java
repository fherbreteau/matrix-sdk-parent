package io.github.fherbreteau.matrix_client.model.message;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.events.ClientEvent;

/**
 * Events and state surrounding an event of a room. Every component is optional in the specification: {@code null} means
 * absent.
 *
 * @param end          the token to paginate forwards with {@code GET /rooms/{roomId}/messages}; {@code null} if absent
 * @param event        the requested event; {@code null} if absent
 * @param eventsAfter  the room events that happened just after the requested event, in chronological order
 * @param eventsBefore the room events that happened just before the requested event, in reverse-chronological order
 * @param start        the token to paginate backwards with {@code GET /rooms/{roomId}/messages}; {@code null} if absent
 * @param state        the state of the room at the last event returned
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidcontexteventid GET
 *       /_matrix/client/v3/rooms/{roomId}/context/{eventId}
 */
public record EventContextResponse(String end, ClientEvent event, List<ClientEvent> eventsAfter,
        List<ClientEvent> eventsBefore, String start, List<ClientEvent> state) {
    /** Creates a EventContextResponse value. */
    public EventContextResponse {
        eventsAfter = ModelValues.immutableValue(eventsAfter);
        eventsBefore = ModelValues.immutableValue(eventsBefore);
        state = ModelValues.immutableValue(state);
    }

}
