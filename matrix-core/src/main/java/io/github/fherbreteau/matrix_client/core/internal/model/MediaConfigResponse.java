package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Response body of the configuration of the content repository.
 *
 * @param mUploadSize the maximum size of an upload in bytes ({@code m.upload.size}); {@code null} when the server does
 *                        not say
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediaconfig GET
 *       /_matrix/client/v1/media/config
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixmediav3config GET /_matrix/media/v3/config
 */
public record MediaConfigResponse(Long mUploadSize) {
}
