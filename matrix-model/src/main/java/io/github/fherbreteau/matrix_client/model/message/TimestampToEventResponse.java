package io.github.fherbreteau.matrix_client.model.message;

import static java.util.Objects.requireNonNull;

import java.time.Instant;

import io.github.fherbreteau.matrix_client.model.EventId;

/**
 * Event of a room closest to a given point in time, in the requested direction.
 *
 * @param eventId        the ID of the event found; never {@code null}
 * @param originServerTs the timestamp of the event found, to check whether it is too far from the requested time; never
 *                           {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidtimestamp_to_event GET
 *       /_matrix/client/v1/rooms/{roomId}/timestamp_to_event
 */
public record TimestampToEventResponse(EventId eventId, Instant originServerTs) {

    /**
     * Creates the result of a timestamp lookup.
     *
     * @param eventId        the ID of the event found
     * @param originServerTs the timestamp of the event found
     * @throws NullPointerException if {@code eventId} or {@code originServerTs} is {@code null}
     */
    public TimestampToEventResponse {
        requireNonNull(eventId);
        requireNonNull(originServerTs);
    }
}
