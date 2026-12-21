package io.github.fherbreteau.matrix_client.model.push;

import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;

/**
 * Format in which the homeserver sends notifications to the push gateway of an HTTP pusher.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3pushersset_request_pusherdata Set pusher
 *       PusherData
 */
public enum PushFormat implements ProtocolEnumValue {
    /**
     * Only the event ID, room ID, counts and device information are sent, without the content of the event
     * ({@code event_id_only}).
     */
    EVENT_ID_ONLY("event_id_only");

    private final String wireValue;

    PushFormat(String wireValue) {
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
