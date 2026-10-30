package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Request body whose only field is the reason of the action: knock, leave, redaction and reports.
 *
 * @param reason the reason of the action; {@code null} for none
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3knockroomidoralias POST
 *       /_matrix/client/v3/knock/{roomIdOrAlias}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidleave POST
 *       /_matrix/client/v3/rooms/{roomId}/leave
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidredacteventidtxnid PUT
 *       /_matrix/client/v3/rooms/{roomId}/redact/{eventId}/{txnId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidreport POST
 *       /_matrix/client/v3/rooms/{roomId}/report
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidreporteventid POST
 *       /_matrix/client/v3/rooms/{roomId}/report/{eventId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3usersuseridreport POST
 *       /_matrix/client/v3/users/{userId}/report
 */
public record ReasonBody(String reason) {
}
