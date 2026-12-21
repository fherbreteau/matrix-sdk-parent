package io.github.fherbreteau.matrix_client.model.events.e2ee;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Encryption algorithm a room key is used with, in the {@code m.room_key} and {@code m.room_key.withheld} events. The
 * specification allows only the Megolm algorithm for these events.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroom_key m.room_key
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroom_keywithheld m.room_key.withheld
 */
public enum RoomKeyAlgorithm implements ProtocolEnumValue {
    /**
     * Megolm, version 1 ({@code m.megolm.v1.aes-sha2}).
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mmegolmv1aes-sha2 m.megolm.v1.aes-sha2
     */
    M_MEGOLM_V1_AES_SHA2("m.megolm.v1.aes-sha2");

    private final String wireValue;

    RoomKeyAlgorithm(String wireValue) {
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
