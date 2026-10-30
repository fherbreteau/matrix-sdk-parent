package io.github.fherbreteau.matrix_client.core.internal.model;

import io.github.fherbreteau.matrix_client.model.RoomId;

/**
 * Body whose only field is a room ID: response of room creation, join and knock, and request of alias creation.
 *
 * @param roomId the room ID
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom POST
 *       /_matrix/client/v3/createRoom
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
 *       /_matrix/client/v3/join/{roomIdOrAlias}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidjoin POST
 *       /_matrix/client/v3/rooms/{roomId}/join
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3knockroomidoralias POST
 *       /_matrix/client/v3/knock/{roomIdOrAlias}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3directoryroomroomalias PUT
 *       /_matrix/client/v3/directory/room/{roomAlias}
 */
public record RoomIdBody(RoomId roomId) {
}
