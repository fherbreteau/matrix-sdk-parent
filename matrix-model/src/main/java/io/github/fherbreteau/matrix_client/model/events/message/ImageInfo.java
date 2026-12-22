package io.github.fherbreteau.matrix_client.model.events.message;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;

/**
 * Metadata about an image, used by image messages, stickers and image packs.
 * <p>
 * At most one of {@code thumbnailUrl} and {@code thumbnailFile} is set: {@code thumbnailUrl} for an unencrypted
 * thumbnail, {@code thumbnailFile} for an encrypted one.
 *
 * @param h               the intended display height of the image in pixels, which may differ from the intrinsic height
 *                            of the file; {@code null} if not given
 * @param isAnimated      whether the original image should be assumed to be animated; {@code null} when the sender
 *                            could not tell. Not to be trusted by receiving clients. Added in Matrix v1.18.
 * @param mimetype        the MIME type of the image, for example {@code image/jpeg}; {@code null} if not given
 * @param size            the size of the image in bytes; {@code null} if not given
 * @param thumbnailFile   the encrypted thumbnail of the image; {@code null} if the thumbnail is not encrypted or absent
 * @param thumbnailInfo   the metadata of the thumbnail; {@code null} if not given
 * @param thumbnailUrl    the {@code mxc://} URI of the unencrypted thumbnail of the image; {@code null} if the
 *                            thumbnail is encrypted or absent
 * @param w               the intended display width of the image in pixels; {@code null} if not given
 * @param otherProperties the other keys of the object, for example custom metadata added by clients; never {@code null}
 *                            once decoded, possibly empty
 * @matrix.changed v1.18 Adds the is_animated property to image metadata.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mimage m.image
 */
public record ImageInfo(Integer h, Boolean isAnimated, String mimetype, Long size, EncryptedFile thumbnailFile,
        ThumbnailInfo thumbnailInfo, URI thumbnailUrl, Integer w, Map<String, Object> otherProperties) {
    /** Creates a ImageInfo value. */
    public ImageInfo {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

}
