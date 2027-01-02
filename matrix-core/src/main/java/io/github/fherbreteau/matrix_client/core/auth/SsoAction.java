package io.github.fherbreteau.matrix_client.core.auth;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * What the user wants to do at the single sign-on redirect.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3loginssoredirect GET
 *       /_matrix/client/v3/login/sso/redirect
 * @matrix.added v1.18
 */
public enum SsoAction implements ProtocolEnumValue {
    /** Signs an existing user in ({@code login}). */
    LOGIN("login"),
    /** Registers a new account ({@code register}). */
    REGISTER("register");

    private final String wireValue;

    SsoAction(String wireValue) {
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
