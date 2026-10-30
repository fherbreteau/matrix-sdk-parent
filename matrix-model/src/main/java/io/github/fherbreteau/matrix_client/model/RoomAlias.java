package io.github.fherbreteau.matrix_client.model;

/**
 * Human-readable alias of a room, of the form {@code #room_alias:domain}.
 * <p>
 * A room has zero or more aliases. The {@code domain} is the server name of the homeserver that created the alias,
 * which other servers contact to resolve it.
 *
 * @param value the room alias, sigil included; never {@code null} or blank
 * @spec https://spec.matrix.org/v1.19/appendices/#room-aliases Room Aliases
 */
public record RoomAlias(String value) {

    /**
     * Creates a room alias.
     *
     * @param value the room alias
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code #}, or does
     *                                      not contain a non-empty localpart and a non-empty domain separated by a
     *                                      colon
     */
    public RoomAlias {
        validate(value, '#');
    }

    /**
     * Creates a room alias from its string representation.
     *
     * @param value the room alias
     * @return the room alias
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code #}, or does
     *                                      not contain a non-empty localpart and a non-empty domain separated by a
     *                                      colon
     */
    public static RoomAlias of(String value) {
        return new RoomAlias(value);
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
     * Returns the room alias, sigil included, exactly as exchanged with the homeserver.
     *
     * @return the room alias
     */
    @Override
    public String toString() {
        return value;
    }

}
