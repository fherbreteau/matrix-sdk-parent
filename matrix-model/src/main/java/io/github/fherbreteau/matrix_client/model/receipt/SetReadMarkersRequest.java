package io.github.fherbreteau.matrix_client.model.receipt;

import io.github.fherbreteau.matrix_client.model.EventId;

/**
 * Request body that moves the fully read marker of a room and, optionally, the read receipts of the user in the same
 * call.
 *
 * @param mFullyRead   the event the fully read marker is moved to, which must belong to the room (JSON name
 *                         {@code m.fully_read}); {@code null} to leave it unchanged
 * @param mRead        the event the public read receipt is moved to, as with {@code /receipt/m.read/{eventId}} (JSON
 *                         name {@code m.read}); {@code null} to leave it unchanged
 * @param mReadPrivate the event the private read receipt is moved to, as with {@code /receipt/m.read.private/{eventId}}
 *                         (JSON name {@code m.read.private}); {@code null} to leave it unchanged
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidread_markers POST
 *       /_matrix/client/v3/rooms/{roomId}/read_markers
 */
public record SetReadMarkersRequest(EventId mFullyRead, EventId mRead, EventId mReadPrivate) {
}
