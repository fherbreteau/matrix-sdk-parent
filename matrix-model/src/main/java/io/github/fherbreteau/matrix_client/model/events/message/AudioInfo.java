package io.github.fherbreteau.matrix_client.model.events.message;

import java.time.Duration;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;

/**
 * Metadata about an audio clip, the {@code info} of an {@code m.audio} message.
 *
 * @param duration        the duration of the audio clip, sent in milliseconds; {@code null} if not given
 * @param mimetype        the MIME type of the audio clip, for example {@code audio/aac}; {@code null} if not given
 * @param size            the size of the audio clip in bytes; {@code null} if not given
 * @param otherProperties the other keys of the object, for example custom metadata added by clients; never {@code null}
 *                            once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#maudio m.audio
 */
public record AudioInfo(Duration duration, String mimetype, Long size, Map<String, Object> otherProperties) {
    /** Creates a AudioInfo value. */
    public AudioInfo {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

}
