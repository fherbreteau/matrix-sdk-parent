package io.github.fherbreteau.matrix_client.model.events.message;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;

/**
 * Metadata about a generic file, the {@code info} of an {@code m.file} message.
 * <p>
 * At most one of {@code thumbnailUrl} and {@code thumbnailFile} is set: {@code thumbnailUrl} for an unencrypted
 * thumbnail, {@code thumbnailFile} for an encrypted one.
 *
 * @param mimetype        the MIME type of the file, for example {@code application/msword}; {@code null} if not given
 * @param size            the size of the file in bytes; {@code null} if not given
 * @param thumbnailFile   the encrypted thumbnail of the file; {@code null} if the thumbnail is not encrypted or absent
 * @param thumbnailInfo   the metadata of the thumbnail; {@code null} if not given
 * @param thumbnailUrl    the {@code mxc://} URI of the unencrypted thumbnail of the file; {@code null} if the thumbnail
 *                            is encrypted or absent
 * @param otherProperties the other keys of the object, for example custom metadata added by clients; never {@code null}
 *                            once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mfile m.file
 */
public record FileInfo(String mimetype, Long size, EncryptedFile thumbnailFile, ThumbnailInfo thumbnailInfo,
        URI thumbnailUrl, Map<String, Object> otherProperties) {
    /** Creates a FileInfo value. */
    public FileInfo {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

}
