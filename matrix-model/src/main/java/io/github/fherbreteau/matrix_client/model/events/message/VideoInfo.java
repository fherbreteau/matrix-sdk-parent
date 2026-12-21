package io.github.fherbreteau.matrix_client.model.events.message;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;

/**
 * Metadata about a video clip, the {@code info} of an {@code m.video} message.
 * <p>
 * At most one of {@code thumbnailUrl} and {@code thumbnailFile} is set: {@code thumbnailUrl} for an unencrypted
 * thumbnail, {@code thumbnailFile} for an encrypted one.
 *
 * @param duration        the duration of the video clip, sent in milliseconds; {@code null} if not given
 * @param h               the height of the video clip in pixels; {@code null} if not given
 * @param mimetype        the MIME type of the video clip, for example {@code video/mp4}; {@code null} if not given
 * @param size            the size of the video clip in bytes; {@code null} if not given
 * @param thumbnailFile   the encrypted image thumbnail of the video clip; {@code null} if the thumbnail is not
 *                            encrypted or absent
 * @param thumbnailInfo   the metadata of the thumbnail; {@code null} if not given
 * @param thumbnailUrl    the {@code mxc://} URI of the unencrypted image thumbnail of the video clip; {@code null} if
 *                            the thumbnail is encrypted or absent
 * @param w               the width of the video clip in pixels; {@code null} if not given
 * @param otherProperties the other keys of the object, for example custom metadata added by clients; never {@code null}
 *                            once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mvideo m.video
 */
public record VideoInfo(Duration duration, Integer h, String mimetype, Long size, EncryptedFile thumbnailFile,
        ThumbnailInfo thumbnailInfo, URI thumbnailUrl, Integer w, Map<String, Object> otherProperties) {
    /** Creates a VideoInfo value. */
    public VideoInfo {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

}
