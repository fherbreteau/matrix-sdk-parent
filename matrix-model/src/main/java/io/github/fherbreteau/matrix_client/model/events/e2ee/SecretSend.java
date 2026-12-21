package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.secret.send} to-device event, which shares a secret with another device in reply to an
 * {@code m.secret.request}. It must be sent encrypted as an {@code m.room.encrypted} event using Olm, and the recipient
 * must check that it comes from a verified device of its own user that the request was sent to.
 *
 * @param requestId       the ID of the {@code m.secret.request} this event replies to; never {@code null}
 * @param secret          the content of the secret; never {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#msecretsend m.secret.send
 * @spec https://spec.matrix.org/v1.19/client-server-api/#sharing Sharing
 */
public record SecretSend(String requestId, String secret, Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.secret.send";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, SecretSend.class);
    }

    /**
     * Creates a secret send content.
     *
     * @param requestId       the ID of the request this event replies to
     * @param secret          the content of the secret
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code requestId} or {@code secret} is {@code null}
     */
    public SecretSend {
        requireNonNull(requestId);
        requireNonNull(secret);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Returns the event type of this content.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }
}
