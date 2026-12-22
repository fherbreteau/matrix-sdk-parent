package io.github.fherbreteau.matrix_client.model.push;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.time.Instant;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.ClientEventWithoutRoomId;

/**
 * Page of the events the user has been, or would have been, notified about.
 *
 * @param nextToken     the token to pass as {@code from} to fetch the next page; {@code null} when there are no more
 *                          results
 * @param notifications the events that triggered notifications
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3notifications GET
 *       /_matrix/client/v3/notifications
 */
public record NotificationsResponse(String nextToken, List<Notification> notifications) {

    /**
     * Creates a page of notifications.
     *
     * @param nextToken     the token to fetch the next page
     * @param notifications the events that triggered notifications
     * @throws NullPointerException if {@code notifications} is {@code null}
     */
    public NotificationsResponse {
        notifications = ModelValues.immutableValue(notifications);

        requireNonNull(notifications);
    }

    /**
     * Event that triggered a notification.
     *
     * @param actions    the actions of the push rule that matched the event; never {@code null}
     * @param event      the event that triggered the notification
     * @param profileTag the profile tag of the rule that matched the event; {@code null} if none
     * @param read       whether the user has sent a read receipt indicating that they have read the event
     * @param roomId     the ID of the room in which the event was posted
     * @param ts         when the notification was sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3notifications_response-200_notification
     *       Notifications Notification
     */
    public record Notification(List<PushAction> actions, ClientEventWithoutRoomId event, String profileTag,
            boolean read, RoomId roomId, Instant ts) {

        /**
         * Creates a notification.
         *
         * @param actions    the actions of the push rule that matched the event
         * @param event      the event that triggered the notification
         * @param profileTag the profile tag of the rule that matched the event
         * @param read       whether the user has read the event
         * @param roomId     the ID of the room in which the event was posted
         * @param ts         when the notification was sent
         * @throws NullPointerException if {@code actions}, {@code event}, {@code roomId} or {@code ts} is {@code null}
         */
        public Notification {
            actions = ModelValues.immutableValue(actions);

            requireNonNull(actions);
            requireNonNull(event);
            requireNonNull(roomId);
            requireNonNull(ts);
        }
    }
}
