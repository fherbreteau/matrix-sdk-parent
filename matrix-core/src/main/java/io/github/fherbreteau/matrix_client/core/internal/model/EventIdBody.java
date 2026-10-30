package io.github.fherbreteau.matrix_client.core.internal.model;

import io.github.fherbreteau.matrix_client.model.EventId;

/**
 * Response body whose only field is the ID of the event created by the request: send, state and redaction.
 *
 * @param eventId the ID of the created event
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidsendeventtypetxnid PUT
 *       /_matrix/client/v3/rooms/{roomId}/send/{eventType}/{txnId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidstateeventtypestatekey PUT
 *       /_matrix/client/v3/rooms/{roomId}/state/{eventType}/{stateKey}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidredacteventidtxnid PUT
 *       /_matrix/client/v3/rooms/{roomId}/redact/{eventId}/{txnId}
 */
public record EventIdBody(EventId eventId) {
}
