package io.github.fherbreteau.matrix_client.model.push;

import static java.util.Objects.requireNonNull;

/**
 * Pusher active for the authenticated user, as listed by the homeserver. {@code GET /pushers} returns them in the
 * {@code pushers} array of its response.
 *
 * @param pushkey           the unique identifier of the pusher, such as the routing token of the notification service;
 *                              at most 512 bytes
 * @param kind              the kind of pusher, such as {@code http} for a pusher that sends HTTP pokes or {@code email}
 * @param appId             the reverse-DNS style identifier of the application; at most 64 characters
 * @param appDisplayName    the name that lets the user identify the application that owns the pusher
 * @param deviceDisplayName the name that lets the user identify the device that owns the pusher
 * @param profileTag        the identifier of the set of device-specific rules the pusher executes; {@code null} if none
 * @param lang              the preferred language for receiving notifications, such as {@code en} or {@code en-US}
 * @param data              the information used by the pusher implementation itself
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushers GET /_matrix/client/v3/pushers
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushers_response-200_pusher Pushers Pusher
 */
public record Pusher(String pushkey, String kind, String appId, String appDisplayName, String deviceDisplayName,
        String profileTag, String lang, PusherData data) {

    /**
     * Creates a pusher.
     *
     * @param pushkey           the unique identifier of the pusher
     * @param kind              the kind of pusher
     * @param appId             the reverse-DNS style identifier of the application
     * @param appDisplayName    the name of the application that owns the pusher
     * @param deviceDisplayName the name of the device that owns the pusher
     * @param profileTag        the identifier of the set of device-specific rules the pusher executes
     * @param lang              the preferred language for receiving notifications
     * @param data              the information used by the pusher implementation itself
     * @throws NullPointerException if any argument other than {@code profileTag} is {@code null}
     */
    public Pusher {
        requireNonNull(pushkey);
        requireNonNull(kind);
        requireNonNull(appId);
        requireNonNull(appDisplayName);
        requireNonNull(deviceDisplayName);
        requireNonNull(lang);
        requireNonNull(data);
    }
}
