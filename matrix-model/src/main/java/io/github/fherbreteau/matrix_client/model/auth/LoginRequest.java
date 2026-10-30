package io.github.fherbreteau.matrix_client.model.auth;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.DeviceId;

/**
 * Request body of the legacy login endpoint, which authenticates a user and returns an access token.
 * <p>
 * The fields to set depend on the login type: {@code m.login.password} needs an {@code identifier} and a
 * {@code password}, {@code m.login.token} needs a {@code token}, and {@code m.login.application_service} needs an
 * {@code identifier} and is sent with the {@code as_token} of the application service.
 *
 * @param type                     the login type, one of the types advertised by {@code GET /login}, for example
 *                                     {@code m.login.password}; never {@code null}
 * @param identifier               who is logging in; {@code null} when the login type does not need one, for example
 *                                     {@code m.login.token}
 * @param password                 the password of the user; required for {@code m.login.password}, {@code null}
 *                                     otherwise
 * @param token                    the login token; required for {@code m.login.token}, {@code null} otherwise
 * @param refreshToken             whether the client supports refresh tokens; {@code null} for the specification
 *                                     default, {@code false}
 * @param deviceId                 the ID of the device to log in with; {@code null} to let the server generate one. An
 *                                     ID that does not match a known device creates a new device with that ID.
 * @param initialDeviceDisplayName the display name of the device, ignored if the device already exists; {@code null}
 *                                     for none
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3login POST /_matrix/client/v3/login
 * @spec https://spec.matrix.org/v1.19/application-service-api/#server-admin-style-permissions Server admin style
 *       permissions
 */
public record LoginRequest(String type, Identifier identifier, String password, String token, Boolean refreshToken,
        DeviceId deviceId, String initialDeviceDisplayName) {

    /** Login type with an identifier and a password. */
    public static final String PASSWORD = "m.login.password";

    /** Login type with a login token, obtained for example through single sign-on. */
    public static final String TOKEN = "m.login.token";

    /** Login type of an application service, for a user of its namespaces. */
    public static final String APPLICATION_SERVICE = "m.login.application_service";

    /**
     * Creates a login request.
     *
     * @param type                     the login type
     * @param identifier               who is logging in, or {@code null}
     * @param password                 the password of the user, or {@code null}
     * @param token                    the login token, or {@code null}
     * @param refreshToken             whether the client supports refresh tokens, or {@code null}
     * @param deviceId                 the ID of the device to log in with, or {@code null}
     * @param initialDeviceDisplayName the display name of the device, or {@code null}
     * @throws NullPointerException if {@code type} is {@code null}, if {@code password} is {@code null} for
     *                                  {@link #PASSWORD}, or if {@code token} is {@code null} for {@link #TOKEN}
     */
    public LoginRequest {
        requireNonNull(type);
        if (PASSWORD.equals(type)) {
            requireNonNull(password, "password is required for " + PASSWORD);
        }
        if (TOKEN.equals(type)) {
            requireNonNull(token, "token is required for " + TOKEN);
        }
    }

    /**
     * Creates a password login request.
     *
     * @param identifier   who is logging in
     * @param password     the password of the user
     * @param refreshToken whether the client supports refresh tokens, or {@code null}
     * @param deviceId     the ID of the device to log in with, or {@code null}
     * @return the login request
     * @throws NullPointerException if {@code password} is {@code null}
     */
    public static LoginRequest password(Identifier identifier, String password, Boolean refreshToken,
            DeviceId deviceId) {
        return new LoginRequest(PASSWORD, identifier, password, null, refreshToken, deviceId, null);
    }

    /**
     * Creates a token login request.
     *
     * @param token        the login token
     * @param refreshToken whether the client supports refresh tokens, or {@code null}
     * @param deviceId     the ID of the device to log in with, or {@code null}
     * @return the login request
     * @throws NullPointerException if {@code token} is {@code null}
     */
    public static LoginRequest token(String token, Boolean refreshToken, DeviceId deviceId) {
        return new LoginRequest(TOKEN, null, null, token, refreshToken, deviceId, null);
    }

    /**
     * Creates the login request of an application service for one of the users of its namespaces.
     *
     * @param identifier   the user to log in
     * @param refreshToken whether the client supports refresh tokens, or {@code null}
     * @param deviceId     the ID of the device to log in with, or {@code null}
     * @return the login request
     */
    public static LoginRequest applicationService(Identifier identifier, Boolean refreshToken, DeviceId deviceId) {
        return new LoginRequest(APPLICATION_SERVICE, identifier, null, null, refreshToken, deviceId, null);
    }

    /**
     * Identifies the user who is logging in. Each implementation is one identifier type of the specification, and
     * carries its type in a {@code type} component sent as the {@code type} field of the identifier.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#identifier-types Identifier types
     */
    public sealed interface Identifier permits UserIdentifier, ThirdPartyIdentifier, PhoneIdentifier {

        /**
         * Returns the identifier type.
         *
         * @return the identifier type, for example {@code m.id.user}
         */
        String type();
    }

    /**
     * Identifies a user by their Matrix user ID or its localpart ({@code m.id.user}).
     *
     * @param type the identifier type, always {@code m.id.user}
     * @param user the fully qualified user ID, or only its localpart
     * @spec https://spec.matrix.org/v1.19/client-server-api/#matrix-user-id Matrix User ID
     */
    public record UserIdentifier(String type, String user) implements Identifier {

        /** Identifier type of a Matrix user ID. */
        public static final String TYPE = "m.id.user";

        /**
         * Creates a user identifier.
         *
         * @param type the identifier type, which must be {@link #TYPE}
         * @param user the fully qualified user ID, or only its localpart
         * @throws NullPointerException     if {@code user} is {@code null}
         * @throws IllegalArgumentException if {@code type} is not {@link #TYPE}
         */
        public UserIdentifier {
            checkType(TYPE, type);
            requireNonNull(user);
        }

        /**
         * Creates a user identifier.
         *
         * @param user the fully qualified user ID, or only its localpart
         * @throws NullPointerException if {@code user} is {@code null}
         */
        public UserIdentifier(String user) {
            this(TYPE, user);
        }
    }

    /**
     * Identifies a user by a third-party identifier bound to their account ({@code m.id.thirdparty}).
     *
     * @param type    the identifier type, always {@code m.id.thirdparty}
     * @param medium  the kind of third-party identifier, for example {@code email}
     * @param address the third-party identifier, in the format of {@code medium}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#third-party-id Third-party ID
     */
    public record ThirdPartyIdentifier(String type, String medium, String address) implements Identifier {

        /** Identifier type of a third-party identifier. */
        public static final String TYPE = "m.id.thirdparty";

        /**
         * Creates a third-party identifier.
         *
         * @param type    the identifier type, which must be {@link #TYPE}
         * @param medium  the kind of third-party identifier
         * @param address the third-party identifier
         * @throws NullPointerException     if {@code medium} or {@code address} is {@code null}
         * @throws IllegalArgumentException if {@code type} is not {@link #TYPE}
         */
        public ThirdPartyIdentifier {
            checkType(TYPE, type);
            requireNonNull(medium);
            requireNonNull(address);
        }

        /**
         * Creates a third-party identifier.
         *
         * @param medium  the kind of third-party identifier, for example {@code email}
         * @param address the third-party identifier, in the format of {@code medium}
         * @throws NullPointerException if {@code medium} or {@code address} is {@code null}
         */
        public ThirdPartyIdentifier(String medium, String address) {
            this(TYPE, medium, address);
        }
    }

    /**
     * Identifies a user by a phone number bound to their account, as entered by the user ({@code m.id.phone}). The
     * homeserver canonicalises it.
     *
     * @param type    the identifier type, always {@code m.id.phone}
     * @param country the two-letter uppercase ISO 3166-1 alpha-2 code of the country the number is dialled from
     * @param phone   the phone number, as entered by the user
     * @spec https://spec.matrix.org/v1.19/client-server-api/#phone-number Phone number
     */
    public record PhoneIdentifier(String type, String country, String phone) implements Identifier {

        /** Identifier type of a phone number. */
        public static final String TYPE = "m.id.phone";

        /**
         * Creates a phone identifier.
         *
         * @param type    the identifier type, which must be {@link #TYPE}
         * @param country the country code
         * @param phone   the phone number
         * @throws NullPointerException     if {@code country} or {@code phone} is {@code null}
         * @throws IllegalArgumentException if {@code type} is not {@link #TYPE}
         */
        public PhoneIdentifier {
            checkType(TYPE, type);
            requireNonNull(country);
            requireNonNull(phone);
        }

        /**
         * Creates a phone identifier.
         *
         * @param country the two-letter uppercase ISO 3166-1 alpha-2 code of the country the number is dialled from
         * @param phone   the phone number, as entered by the user
         * @throws NullPointerException if {@code country} or {@code phone} is {@code null}
         */
        public PhoneIdentifier(String country, String phone) {
            this(TYPE, country, phone);
        }
    }

    private static void checkType(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new IllegalArgumentException("identifier type must be " + expected + ": " + actual);
        }
    }
}
