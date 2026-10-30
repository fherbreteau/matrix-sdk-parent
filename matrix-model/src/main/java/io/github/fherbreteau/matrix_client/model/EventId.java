package io.github.fherbreteau.matrix_client.model;

/**
 * Identifier of an event, of the form {@code $opaque_id}.
 * <p>
 * The exact format depends on the room version: early room versions include a {@code :domain} suffix, recent ones use a
 * base64-encoded hash. Event IDs are case-sensitive and must be handled as opaque strings.
 *
 * @param value the event ID, sigil included; never {@code null} or blank
 * @spec https://spec.matrix.org/v1.19/appendices/#event-ids Event IDs
 */
public record EventId(String value) {

    /**
     * Creates an event identifier.
     *
     * @param value the event ID
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code $}, or has
     *                                      nothing after the sigil
     */
    public EventId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("identifier is required");
        }
        if (value.charAt(0) != '$') {
            throw new IllegalArgumentException("identifier must start with '$': " + value);
        }
        if (value.length() < 2) {
            throw new IllegalArgumentException("identifier must have a non-empty localpart: " + value);
        }
    }

    /**
     * Creates an event identifier from its string representation.
     *
     * @param value the event ID
     * @return the event identifier
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code $}, or has
     *                                      nothing after the sigil
     */
    public static EventId of(String value) {
        return new EventId(value);
    }

    /**
     * Returns the event ID, sigil included, exactly as exchanged with the homeserver.
     *
     * @return the event ID
     */
    @Override
    public String toString() {
        return value;
    }
}
