package io.github.fherbreteau.matrix_client.model.account;

/**
 * Email address used as a third-party identifier (medium {@code email}), for example to invite a user or to bind an
 * address to an account.
 * <p>
 * The specification does not define a syntax for email addresses, so this type only checks the minimum: a non-empty
 * local part and a non-empty domain separated by {@code @}. The homeserver or the identity server does the real
 * validation.
 *
 * @param value the email address, of the form {@code localpart@domain}; never {@code null} or blank
 * @spec https://spec.matrix.org/v1.19/appendices/#3pid-types 3PID Types
 */
public record EmailAddress(String value) {

    /**
     * Creates an email address.
     *
     * @param value the email address
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, or without a local part and a domain
     *                                      separated by {@code @}
     */
    public EmailAddress {
        validate(value);
    }

    /**
     * Creates an email address from its string representation.
     *
     * @param value the email address
     * @return the email address
     * @throws IllegalArgumentException if {@code value} is {@code null}, blank, or without a local part and a domain
     *                                      separated by {@code @}
     */
    public static EmailAddress of(String value) {
        return new EmailAddress(value);
    }

    private void validate(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("identifier is required");
        }
        int at = value.lastIndexOf('@');
        if (at <= 0 || at == value.length() - 1) {
            throw new IllegalArgumentException("email is not valid");
        }
    }

    /**
     * Returns the email address as given at creation.
     *
     * @return the email address
     */
    @Override
    public String toString() {
        return value;
    }
}