package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Request body of a receipt.
 *
 * @param threadId the thread the receipt belongs to, {@code main} for the main timeline; {@code null} for an unthreaded
 *                     receipt
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidreceiptreceipttypeeventid POST
 *       /_matrix/client/v3/rooms/{roomId}/receipt/{receiptType}/{eventId}
 */
public record ReceiptRequest(String threadId) {
}
