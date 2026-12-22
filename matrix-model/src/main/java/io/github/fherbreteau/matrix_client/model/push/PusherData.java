package io.github.fherbreteau.matrix_client.model.push;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.net.URI;
import java.util.Map;

/**
 * Information used by the pusher implementation itself. The homeserver forwards every field except {@code url} to the
 * push gateway when it sends a notification.
 *
 * @param url             for an {@code http} pusher, the URL notifications are sent to: an HTTPS URL whose path is
 *                            {@code /_matrix/push/v1/notify}; {@code null} for other kinds of pusher
 * @param format          the format in which notifications are sent to the push gateway; {@code null} to send every
 *                            event-related field
 * @param otherProperties the custom fields the client passes to its push gateway, whose values can be of any JSON type;
 *                            empty or {@code null} if there is none
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushers_response-200_pusherdata Pushers
 *       PusherData
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3pushersset_request_pusherdata Set pusher
 *       PusherData
 */
public record PusherData(URI url, PushFormat format, Map<String, Object> otherProperties) {
    /** Creates a PusherData value. */
    public PusherData {
        otherProperties = ModelValues.immutableValue(otherProperties);
    }

}
