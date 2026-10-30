package io.github.fherbreteau.matrix_client.model.push;

import static java.util.Objects.requireNonNull;

/**
 * Request body that creates, updates or deletes a pusher of the authenticated user. The pusher is identified by its
 * {@code appId} and {@code pushkey}: it is created or updated when {@code kind} is not {@code null}, and deleted when
 * {@code kind} is {@code null}.
 * <p>
 * The {@code kind} field is required in the JSON body even when it is {@code null}: a codec must write it explicitly.
 *
 * @param pushkey           the unique identifier of the pusher, such as the APNS token or the registration ID of the
 *                              notification service, or the email address for an {@code email} pusher; at most 512
 *                              bytes
 * @param kind              the kind of pusher: {@code http} for a pusher that sends HTTP pokes, {@code email} for a
 *                              pusher that emails the user; {@code null} to delete the pusher
 * @param appId             the reverse-DNS style identifier of the application, preferably ending with the platform, or
 *                              {@code m.email} for an {@code email} pusher; at most 64 characters
 * @param appDisplayName    the name that lets the user identify the application that owns the pusher; required when
 *                              {@code kind} is not {@code null}
 * @param deviceDisplayName the name that lets the user identify the device that owns the pusher; required when
 *                              {@code kind} is not {@code null}
 * @param profileTag        the identifier of the set of device-specific rules the pusher executes; {@code null} for
 *                              none
 * @param lang              the preferred language for receiving notifications, such as {@code en} or {@code en-US};
 *                              required when {@code kind} is not {@code null}
 * @param data              the information used by the pusher implementation itself, which must contain the {@code url}
 *                              for an {@code http} pusher; required when {@code kind} is not {@code null}
 * @param append            whether the homeserver adds this pusher in addition to the pushers of other users with the
 *                              same {@code appId} and {@code pushkey} instead of removing them; {@code null} for the
 *                              specification default, {@code false}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3pushersset POST
 *       /_matrix/client/v3/pushers/set
 */
public record SetPusherRequest(String pushkey, String kind, String appId, String appDisplayName,
        String deviceDisplayName, String profileTag, String lang, PusherData data, Boolean append) {

    /**
     * Creates a pusher modification request.
     *
     * @param pushkey           the unique identifier of the pusher
     * @param kind              the kind of pusher, or {@code null} to delete it
     * @param appId             the reverse-DNS style identifier of the application
     * @param appDisplayName    the name of the application that owns the pusher
     * @param deviceDisplayName the name of the device that owns the pusher
     * @param profileTag        the identifier of the set of device-specific rules the pusher executes
     * @param lang              the preferred language for receiving notifications
     * @param data              the information used by the pusher implementation itself
     * @param append            whether the pusher is added to the pushers of other users
     * @throws NullPointerException if {@code pushkey} or {@code appId} is {@code null}
     */
    public SetPusherRequest {
        requireNonNull(pushkey);
        requireNonNull(appId);
    }
}
