package io.github.fherbreteau.matrix_client.model;

/**
 * Unique identifier of a room, of the form {@code !opaque_id} or {@code !opaque_id:domain} depending on the room
 * version.
 * <p>
 * Room IDs are case-sensitive and must be handled as opaque strings, even when they contain a domain.
 * <p>
 * Both forms are accepted: room versions 1 to 11 use {@code !opaque_id:domain}, room version 12 and later use
 * {@code !opaque_id} without a domain.
 *
 * @param value the room ID, sigil included; never {@code null} or blank
 * @spec https://spec.matrix.org/v1.19/appendices/#room-ids Room IDs
 * @matrix.changed v1.16 Room IDs can have no domain, depending on the room version.
 */
public record RoomId(String value) {

    /**
     * Creates a room identifier.
     *
     * @param value the room ID
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code !}, has no
     *                                      opaque ID after the sigil, or has a colon with an empty opaque ID or an
     *                                      empty domain around it
     */
    public RoomId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("identifier is required");
        }
        if (value.charAt(0) != '!') {
            throw new IllegalArgumentException("identifier must start with '!': " + value);
        }
        int colon = value.indexOf(':');
        if (value.length() == 1 || colon == 1 || colon == value.length() - 1) {
            throw new IllegalArgumentException(
                    "identifier must contain a non-empty opaque ID, and a non-empty domain after a colon: " + value);
        }
    }

    /**
     * Creates a room identifier from its string representation.
     *
     * @param value the room ID
     * @return the room identifier
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code !}, has no
     *                                      opaque ID after the sigil, or has a colon with an empty opaque ID or an
     *                                      empty domain around it
     */
    public static RoomId of(String value) {
        return new RoomId(value);
    }

    static void validate(String value, char prefix) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("identifier is required");
        }
        if (value.charAt(0) != prefix) {
            throw new IllegalArgumentException("identifier must start with '" + prefix + "': " + value);
        }
        int colon = value.indexOf(':');
        if (colon < 2 || colon == value.length() - 1) {
            throw new IllegalArgumentException(
                    "identifier must contain a non-empty localpart and server name: " + value);
        }
    }

    /**
     * Returns the room ID, sigil included, exactly as exchanged with the homeserver.
     *
     * @return the room ID
     */
    @Override
    public String toString() {
        return value;
    }
}
