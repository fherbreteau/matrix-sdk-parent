package io.github.fherbreteau.matrix_client.model;

/**
 * Identifier of a user (also called MXID), of the form {@code @localpart:domain}, where {@code domain} is the server
 * name of the homeserver that allocated the account.
 * <p>
 * The characters of the localpart are not checked: the specification requires clients to accept historical user IDs,
 * whose localparts may contain characters outside the current grammar.
 *
 * @param value the user ID, sigil included; never {@code null} or blank
 * @spec https://spec.matrix.org/v1.19/appendices/#user-identifiers User Identifiers
 * @spec https://spec.matrix.org/v1.19/appendices/#historical-user-ids Historical User IDs
 */
public record UserId(String value) {

    /**
     * Creates a user identifier.
     *
     * @param value the user ID
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code @}, or does
     *                                      not contain a non-empty localpart and a non-empty domain separated by a
     *                                      colon
     */
    public UserId {
        RoomId.validate(value, '@');
    }

    /**
     * Creates a user identifier from its string representation.
     *
     * @param value the user ID
     * @return the user identifier
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, does not start with {@code @}, or does
     *                                      not contain a non-empty localpart and a non-empty domain separated by a
     *                                      colon
     */
    public static UserId of(String value) {
        return new UserId(value);
    }

    /**
     * Returns the user ID, sigil included, exactly as exchanged with the homeserver.
     *
     * @return the user ID
     */
    @Override
    public String toString() {
        return value;
    }
}