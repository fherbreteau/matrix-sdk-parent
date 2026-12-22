package io.github.fherbreteau.matrix_client.model.room;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Encryption algorithm of the messages of a room, set by the {@code m.room.encryption} state event and advertised in
 * the room summaries returned by the room summary and space hierarchy endpoints. The specification defines a closed set
 * of values.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomencryption m.room.encryption
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1room_summaryroomidoralias GET
 *       /_matrix/client/v1/room_summary/{roomIdOrAlias}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidhierarchy GET
 *       /_matrix/client/v1/rooms/{roomId}/hierarchy
 */
public enum RoomEncryptionAlgorithm implements ProtocolEnumValue {
    /** Megolm encryption with AES-256, SHA-256 and Curve25519 ({@code m.megolm.v1.aes-sha2}). */
    M_MEGOLM_V1_AES_SHA2("m.megolm.v1.aes-sha2");

    private final String wireValue;

    RoomEncryptionAlgorithm(String wireValue) {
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
