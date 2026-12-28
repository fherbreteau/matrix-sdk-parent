package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;

import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/** What the room handles of a client share. */
record RoomContext(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication,
        EventMapperImpl eventMapper, ServerCompatibility compatibility, RoomVersions roomVersions,
        boolean applicationService) {
}
