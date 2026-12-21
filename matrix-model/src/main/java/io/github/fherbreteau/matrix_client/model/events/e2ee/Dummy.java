package io.github.fherbreteau.matrix_client.model.events.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.dummy} to-device event, which signals a new Olm session to the recipient device. It has no
 * field, and is typically sent encrypted as an {@code m.room.encrypted} event.
 *
 * @param otherProperties the keys of the content, which the specification does not define; never {@code null} once
 *                            decoded, normally empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mdummy m.dummy
 */
public record Dummy(Map<String, Object> otherProperties) implements EventContent {
    /** Creates a Dummy value. */
    public Dummy {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.dummy";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Dummy.class);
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
