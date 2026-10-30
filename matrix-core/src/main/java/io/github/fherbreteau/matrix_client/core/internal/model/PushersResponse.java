package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.push.Pusher;

/**
 * Response body of the list of the pushers of the user.
 *
 * @param pushers the pushers of the user
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushers GET /_matrix/client/v3/pushers
 */
public record PushersResponse(List<Pusher> pushers) {
}
