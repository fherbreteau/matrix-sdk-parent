package io.github.fherbreteau.matrix_client.model.account;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Kind of third-party identifier that the homeserver can associate with an account as administrative contact.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3account3pid GET
 *       /_matrix/client/v3/account/3pid
 * @spec https://spec.matrix.org/v1.19/appendices/#3pid-types 3PID Types
 */
public enum ThirdPartyMedium implements ProtocolEnumValue {
    /** Email address ({@code email}). */
    EMAIL("email"),
    /** Phone number, in the MSISDN format ({@code msisdn}). */
    MSISDN("msisdn");

    private final String wireValue;

    ThirdPartyMedium(String wireValue) {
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
