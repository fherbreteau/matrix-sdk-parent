package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.room.encrypted} event encrypted with an algorithm the specification does not define, for
 * example an experimental algorithm with a namespaced name. The SDK cannot decrypt it.
 * <p>
 * The {@code ciphertext} field and the other fields of the algorithm are kept in {@code otherProperties}, since their
 * shape depends on the algorithm.
 *
 * @param algorithm       the encryption algorithm, other than {@value OlmV1Encrypted#ALGORITHM_NAME} and
 *                            {@value MegolmV1Encrypted#ALGORITHM_NAME}; never {@code null}
 * @param mRelatesTo      the relationship of the event to another event ({@code m.relates_to}), sent in the cleartext
 *                            content of an encrypted room event; {@code null} if absent
 * @param otherProperties the other keys of the content, including {@code ciphertext}; never {@code null} once decoded
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomencrypted m.room.encrypted
 * @spec https://spec.matrix.org/v1.19/client-server-api/#messaging-algorithm-names Messaging Algorithm Names
 */
public record UnknownEncrypted(String algorithm, RelatesTo mRelatesTo, Map<String, Object> otherProperties)
        implements Encrypted {

    static {
        EventRegistrar.getInstance().registerEncrypted(TYPE, null, UnknownEncrypted.class);
    }

    /**
     * Creates the content of an event encrypted with an unknown algorithm.
     *
     * @param algorithm       the encryption algorithm
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code algorithm} is {@code null}
     */
    public UnknownEncrypted {
        requireNonNull(algorithm);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }
}
