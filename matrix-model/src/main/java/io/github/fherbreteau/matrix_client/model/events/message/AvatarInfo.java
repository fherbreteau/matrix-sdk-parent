package io.github.fherbreteau.matrix_client.model.events.message;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;

/**
 * Metadata about an avatar image, the {@code info} of an {@code m.room.avatar} event.
 *
 * @param h               the intended display height of the image in pixels, which may differ from the intrinsic height
 *                            of the file; {@code null} if not given
 * @param mimetype        the MIME type of the image, for example {@code image/jpeg}; {@code null} if not given
 * @param size            the size of the image in bytes; {@code null} if not given
 * @param thumbnailInfo   the metadata of the thumbnail; {@code null} if not given
 * @param thumbnailUrl    the {@code mxc://} URI of a thumbnail of the image; {@code null} if not given
 * @param w               the intended display width of the image in pixels; {@code null} if not given
 * @param otherProperties the other keys of the object, for example custom metadata added by clients; never {@code null}
 *                            once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomavatar m.room.avatar
 */
public record AvatarInfo(Integer h, String mimetype, Long size, ThumbnailInfo thumbnailInfo, URI thumbnailUrl,
        Integer w, Map<String, Object> otherProperties) {
    /** Creates a AvatarInfo value. */
    public AvatarInfo {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

}
