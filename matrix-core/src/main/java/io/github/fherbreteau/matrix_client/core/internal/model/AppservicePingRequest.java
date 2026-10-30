package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Request body of the ping of an application service through the homeserver.
 *
 * @param transactionId an optional transaction ID, sent back by the homeserver to the application service; {@code null}
 *                          for none
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv1appserviceappserviceidping POST
 *       /_matrix/client/v1/appservice/{appserviceId}/ping
 */
public record AppservicePingRequest(String transactionId) {
}
