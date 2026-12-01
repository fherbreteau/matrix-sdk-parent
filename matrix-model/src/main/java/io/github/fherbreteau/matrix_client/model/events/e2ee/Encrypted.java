package io.github.fherbreteau.matrix_client.model.events.e2ee;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.EventContent;

/**
 * Content of an {@code m.room.encrypted} event, an event whose real type and content are encrypted. It is sent either
 * in a room, as a room event, or to a device, as a to-device event.
 * <p>
 * The {@code algorithm} field discriminates the implementations, since it determines the other fields of the content:
 * {@link OlmV1Encrypted} for {@value OlmV1Encrypted#ALGORITHM_NAME}, {@link MegolmV1Encrypted} for
 * {@value MegolmV1Encrypted#ALGORITHM_NAME}, and {@link UnknownEncrypted} for any other algorithm. The event schema
 * lists only these two algorithms, but the specification allows implementations to experiment with other algorithms
 * under a namespaced name, so the set is treated as open.
 * <p>
 * The decrypted payload holds the real event type and content: an {@link OlmPayload} for Olm, and an object with
 * {@code type}, {@code content} and {@code room_id} for Megolm. In a room, the {@code m.relates_to} property of the
 * event is sent in the cleartext content (see {@link MegolmV1Encrypted#mRelatesTo()}); a copy found in the decrypted
 * payload must be ignored.
 * <p>
 * A redacted encrypted event has an empty content: it does not fit any implementation and is returned by the mapper as
 * an {@link UnknownEventContent}.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomencrypted m.room.encrypted
 * @spec https://spec.matrix.org/v1.19/client-server-api/#messaging-algorithms Messaging Algorithms
 */
public sealed interface Encrypted extends EventContent permits OlmV1Encrypted, MegolmV1Encrypted, UnknownEncrypted {

    /** Event type of an encrypted event. */
    String TYPE = "m.room.encrypted";

    /**
     * Returns the event type of an encrypted event.
     *
     * @return {@value #TYPE}
     */
    @Override
    default String eventType() {
        return TYPE;
    }

    /**
     * Returns the encryption algorithm used to encrypt the event, which selects the implementation.
     *
     * @return the algorithm, for example {@code m.megolm.v1.aes-sha2}; never {@code null}
     */
    String algorithm();

    /**
     * Returns the keys of the content that match no field of the algorithm.
     *
     * @return the other keys; never {@code null} once decoded, possibly empty
     */
    Map<String, Object> otherProperties();
}
