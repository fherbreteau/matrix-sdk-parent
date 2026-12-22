package io.github.fherbreteau.matrix_client.model.events.message;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;

/**
 * Metadata about a thumbnail image.
 *
 * @param h               the intended display height of the thumbnail in pixels, which may differ from the intrinsic
 *                            height of the file; {@code null} if not given
 * @param mimetype        the MIME type of the thumbnail, for example {@code image/jpeg}; {@code null} if not given
 * @param size            the size of the thumbnail in bytes; {@code null} if not given
 * @param w               the intended display width of the thumbnail in pixels; {@code null} if not given
 * @param otherProperties the other keys of the object, for example custom metadata added by clients; never {@code null}
 *                            once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mimage m.image
 */
public record ThumbnailInfo(Integer h, String mimetype, Long size, Integer w, Map<String, Object> otherProperties) {
    /** Creates a ThumbnailInfo value. */
    public ThumbnailInfo {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

}
