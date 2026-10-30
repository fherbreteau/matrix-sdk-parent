package io.github.fherbreteau.matrix_client.core.internal.model;

import java.net.URI;

/**
 * Response body of a media upload.
 *
 * @param contentUri the {@code mxc://} URI of the uploaded content
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixmediav3upload POST /_matrix/media/v3/upload
 */
public record ContentUriResponse(URI contentUri) {
}
