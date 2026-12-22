package io.github.fherbreteau.matrix_client.model.events.account;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.fully_read} room account data event, which holds the location of the fully read marker of the
 * user in the room: the last event of the part of the history the user has read.
 * <p>
 * Clients cannot set this event directly in the room account data: they update it through the read markers API. When
 * the event does not exist, the fully read marker is the location of the read receipt of the user.
 *
 * @param eventId         the event the fully read marker is located at; never {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mfully_read m.fully_read
 * @spec https://spec.matrix.org/v1.19/client-server-api/#fully-read-markers Fully read markers
 */
public record FullyRead(EventId eventId, Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.fully_read";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, FullyRead.class);
    }

    /**
     * Creates a fully read marker content.
     *
     * @param eventId         the event the fully read marker is located at
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code eventId} is {@code null}
     */
    public FullyRead {
        requireNonNull(eventId);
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
