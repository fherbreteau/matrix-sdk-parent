package io.github.fherbreteau.matrix_client.core.internal.model;

import java.time.Duration;

/**
 * Response body of the ping of an application service through the homeserver.
 *
 * @param durationMs the time the homeserver waited for the application service to answer, sent in milliseconds
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv1appserviceappserviceidping POST
 *       /_matrix/client/v1/appservice/{appserviceId}/ping
 */
public record AppservicePingResponse(Duration durationMs) {
}
