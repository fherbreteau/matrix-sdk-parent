package io.github.fherbreteau.matrix_client.core.internal.model;

import io.github.fherbreteau.matrix_client.model.room.Visibility;

/**
 * Request and response body of the visibility of a room in the room directory.
 *
 * @param visibility whether the room is listed in the published room directory
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3directorylistroomroomid GET
 *       /_matrix/client/v3/directory/list/room/{roomId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3directorylistroomroomid PUT
 *       /_matrix/client/v3/directory/list/room/{roomId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3directorylistappservicenetworkidroomid PUT
 *       /_matrix/client/v3/directory/list/appservice/{networkId}/{roomId}
 */
public record VisibilityBody(Visibility visibility) {
}
