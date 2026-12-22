package io.github.fherbreteau.matrix_client.model.events.message;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;

/**
 * Metadata about a location, the {@code info} of an {@code m.location} message: a thumbnail image of the location.
 * <p>
 * At most one of {@code thumbnailUrl} and {@code thumbnailFile} is set: {@code thumbnailUrl} for an unencrypted
 * thumbnail, {@code thumbnailFile} for an encrypted one.
 *
 * @param thumbnailFile   the encrypted thumbnail of the location; {@code null} if the thumbnail is not encrypted or
 *                            absent
 * @param thumbnailInfo   the metadata of the thumbnail; {@code null} if not given
 * @param thumbnailUrl    the {@code mxc://} URI of the unencrypted thumbnail of the location; {@code null} if the
 *                            thumbnail is encrypted or absent
 * @param otherProperties the other keys of the object, for example custom metadata added by clients; never {@code null}
 *                            once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mlocation m.location
 */
public record LocationInfo(EncryptedFile thumbnailFile, ThumbnailInfo thumbnailInfo, URI thumbnailUrl,
        Map<String, Object> otherProperties) {
    /** Creates a LocationInfo value. */
    public LocationInfo {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

}
