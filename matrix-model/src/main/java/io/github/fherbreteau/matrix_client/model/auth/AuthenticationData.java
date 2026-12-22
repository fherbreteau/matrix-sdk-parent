package io.github.fherbreteau.matrix_client.model.auth;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

/**
 * Authentication data submitted by the client in the {@code auth} field of a request that uses the User-Interactive
 * Authentication API, to complete one stage of an authentication flow.
 * <p>
 * The keys other than {@code type} and {@code session} depend on the authentication type, for example
 * {@code identifier} and {@code password} for {@code m.login.password}, {@code response} for {@code m.login.recaptcha},
 * {@code threepid_creds} for {@code m.login.email.identity} or {@code token} for {@code m.login.registration_token}.
 *
 * @param type            the authentication type the client is attempting to complete, for example
 *                            {@code m.login.password}; {@code null} when the client only sends the {@code session} to
 *                            report a stage completed out-of-band, such as through the fallback web page or for the
 *                            {@code m.oauth} type
 * @param session         the session identifier given by the homeserver in its previous 401 response; {@code null} if
 *                            the homeserver did not give one
 * @param otherProperties the keys specific to the authentication type, keyed by name; {@code null} or empty if the type
 *                            defines none
 * @spec https://spec.matrix.org/v1.19/client-server-api/#user-interactive-authentication-api User-Interactive
 *       Authentication API
 * @spec https://spec.matrix.org/v1.19/client-server-api/#authentication-types Authentication types
 */
public record AuthenticationData(String type, String session, Map<String, Object> otherProperties) {
    /** Creates a AuthenticationData value. */
    public AuthenticationData {
        otherProperties = ModelValues.immutableValue(otherProperties);
    }

}
