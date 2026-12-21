package io.github.fherbreteau.matrix_client.model.media;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.net.URI;
import java.util.Map;

/**
 * OpenGraph data of a URL, computed by the homeserver to render a preview. Every field is optional: the response may be
 * empty.
 * <p>
 * The same body is returned by the authenticated endpoint and by the deprecated unauthenticated one it replaces.
 *
 * @param matrixImageSize the size of the preview image in bytes (JSON name {@code matrix:image:size}); {@code null} if
 *                            there is no image
 * @param ogImage         the {@code mxc://} URI of the preview image (JSON name {@code og:image}); {@code null} if
 *                            there is no image
 * @param otherProperties the other OpenGraph properties, keyed by their OpenGraph name such as {@code og:title}, whose
 *                            values can be of any JSON type; empty or {@code null} if there is none
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediapreview_url GET
 *       /_matrix/client/v1/media/preview_url
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixmediav3preview_url GET /_matrix/media/v3/preview_url
 */
public record UrlPreviewResponse(Long matrixImageSize, URI ogImage, Map<String, Object> otherProperties) {
    /** Creates a UrlPreviewResponse value. */
    public UrlPreviewResponse {
        otherProperties = ModelValues.immutableValue(otherProperties);
    }

}
