package io.github.fherbreteau.matrix_client.model.auth;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Kind of application registering with the authorization server, which decides the redirect URIs it may use.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#client-registration Client registration
 * @matrix.added v1.15
 */
public enum OAuthApplicationType implements ProtocolEnumValue {
    /** An application running in a browser, whose redirect URIs use {@code https} ({@code web}). */
    WEB("web"),
    /**
     * An application installed on a device, which may also use private-use URI schemes and loopback redirect URIs
     * ({@code native}).
     */
    NATIVE("native");

    private final String wireValue;

    OAuthApplicationType(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * Returns the exact protocol token.
     *
     * @return the protocol token
     */
    @Override
    public String wireValue() {
        return wireValue;
    }

}
