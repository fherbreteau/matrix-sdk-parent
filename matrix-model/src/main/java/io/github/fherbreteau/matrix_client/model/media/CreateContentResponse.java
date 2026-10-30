package io.github.fherbreteau.matrix_client.model.media;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.time.Instant;

/**
 * Content URI reserved by the homeserver before the content is uploaded with
 * {@code PUT /_matrix/media/v3/upload/{serverName}/{mediaId}}.
 *
 * @param contentUri      the {@code mxc://} URI at which the content will be available once uploaded
 * @param unusedExpiresAt when the reserved media ID expires if no content is uploaded; {@code null} if the server does
 *                            not enforce an expiration
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixmediav1create POST /_matrix/media/v1/create
 */
public record CreateContentResponse(URI contentUri, Instant unusedExpiresAt) {

    /**
     * Creates a reserved content URI.
     *
     * @param contentUri      the {@code mxc://} URI at which the content will be available
     * @param unusedExpiresAt when the reserved media ID expires if no content is uploaded
     * @throws NullPointerException if {@code contentUri} is {@code null}
     */
    public CreateContentResponse {
        requireNonNull(contentUri);
    }
}
