package io.github.fherbreteau.matrix_client.model;

/**
 * Reference to a room by either its room ID ({@code !...}) or one of its aliases ({@code #...}), as accepted by the
 * endpoints whose path contains {@code {roomIdOrAlias}}, such as joining or knocking on a room.
 *
 * @param value the room ID or room alias, sigil included; never {@code null} or blank
 * @spec https://spec.matrix.org/v1.19/appendices/#room-ids Room IDs
 * @spec https://spec.matrix.org/v1.19/appendices/#room-aliases Room Aliases
 */
public record RoomIdOrAlias(String value) {

    /**
     * Creates a reference to a room.
     *
     * @param value the room ID or room alias
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code !} or
     *                                      {@code #}, or does not contain a non-empty localpart and a non-empty domain
     *                                      separated by a colon
     */
    public RoomIdOrAlias {
        validate(value, '!', '#');
    }

    /**
     * Creates a reference to a room from its string representation.
     *
     * @param value the room ID or room alias
     * @return the reference to the room
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code !} or
     *                                      {@code #}, or does not contain a non-empty localpart and a non-empty domain
     *                                      separated by a colon
     */
    public static RoomIdOrAlias of(String value) {
        return new RoomIdOrAlias(value);
    }

    private void validate(String value, char... prefix) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("identifier is required");
        }
        String prefixes = new String(prefix);
        if (prefixes.indexOf(value.charAt(0)) >= 0) {
            throw new IllegalArgumentException("identifier must start with one of '" + prefixes + "': " + value);
        }
        int colon = value.indexOf(':');
        if (colon < 2 || colon == value.length() - 1) {
            throw new IllegalArgumentException(
                    "identifier must contain a non-empty localpart and server name: " + value);
        }
    }

    /**
     * Returns the room ID or room alias, sigil included, exactly as exchanged with the homeserver.
     *
     * @return the room ID or room alias
     */
    @Override
    public String toString() {
        return value;
    }

}
