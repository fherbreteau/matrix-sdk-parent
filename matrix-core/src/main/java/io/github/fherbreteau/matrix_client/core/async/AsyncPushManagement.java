package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.PushManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.push.NotificationsResponse;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushRule;
import io.github.fherbreteau.matrix_client.model.push.PushRuleset;
import io.github.fherbreteau.matrix_client.model.push.Pusher;
import io.github.fherbreteau.matrix_client.model.push.SetPushRuleRequest;
import io.github.fherbreteau.matrix_client.model.push.SetPusherRequest;
import io.github.fherbreteau.matrix_client.model.receipt.SetReadMarkersRequest;
import io.github.fherbreteau.matrix_client.model.typing.SetTypingRequest;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link PushManagement}. Every operation returns without waiting for the network and gives the
 * result of the blocking form. The exceptions documented as thrown complete the returned future instead, and cancelling
 * a future cancels the request in flight.
 */
public interface AsyncPushManagement {

    /**
     * Retrieves the global push ruleset for the authenticated user.
     *
     * @return a future completed with the user's global push rules
     * @throws MatrixException if the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrules GET
     *       /_matrix/client/v3/pushrules/
     */
    CompletableFuture<PushRuleset> getPushRules();

    /**
     * Retrieves one global push rule.
     *
     * @param kind   rule kind, such as {@code override}, {@code underride}, {@code sender}, {@code room}, or
     *                   {@code content}
     * @param ruleId rule identifier
     * @return a future completed with the requested rule
     * @throws IllegalArgumentException if either string is {@code null} or blank
     * @throws MatrixException          if the rule is unknown or the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrulesglobalkindruleid GET
     *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}
     */
    CompletableFuture<PushRule> getPushRule(String kind, String ruleId);

    /**
     * Creates or updates a global push rule.
     *
     * @param kind    rule kind
     * @param ruleId  rule identifier
     * @param before  rule ID before which to place this rule, or {@code null}
     * @param after   rule ID after which to place this rule, or {@code null}
     * @param request rule conditions and actions
     * @return a future completed once the operation is done
     * @throws IllegalArgumentException if both {@code before} and {@code after} are supplied, or {@code kind} or
     *                                      {@code ruleId} is null or blank
     * @throws NullPointerException     if {@code request} is {@code null}
     * @throws MatrixException          if the homeserver rejects the rule, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3pushrulesglobalkindruleid PUT
     *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}
     */
    CompletableFuture<Void> setPushRule(String kind, String ruleId, String before, String after,
            SetPushRuleRequest request);

    /**
     * Deletes a global push rule.
     *
     * @param kind   rule kind
     * @param ruleId rule identifier
     * @return a future completed once the operation is done
     * @throws IllegalArgumentException if {@code kind} or {@code ruleId} is {@code null} or blank
     * @throws MatrixException          if the rule is unknown or the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3pushrulesglobalkindruleid DELETE
     *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}
     */
    CompletableFuture<Void> deletePushRule(String kind, String ruleId);

    /**
     * Retrieves the actions configured for a global push rule.
     *
     * @param kind   rule kind
     * @param ruleId rule identifier
     * @return a future completed with actions performed when the rule matches
     * @throws IllegalArgumentException if {@code kind} or {@code ruleId} is {@code null} or blank
     * @throws MatrixException          if the rule is unknown or the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrulesglobalkindruleidactions GET
     *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}/actions
     */
    CompletableFuture<List<PushAction>> getPushRuleActions(String kind, String ruleId);

    /**
     * Replaces the actions configured for a global push rule.
     *
     * @param kind    rule kind
     * @param ruleId  rule identifier
     * @param actions new actions for the rule
     * @return a future completed once the operation is done
     * @throws IllegalArgumentException if {@code kind} or {@code ruleId} is {@code null} or blank
     * @throws NullPointerException     if {@code actions} is {@code null}
     * @throws MatrixException          if the rule is unknown or the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3pushrulesglobalkindruleidactions PUT
     *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}/actions
     */
    CompletableFuture<Void> setPushRuleActions(String kind, String ruleId, List<PushAction> actions);

    /**
     * Checks whether a global push rule is enabled.
     *
     * @param kind   rule kind
     * @param ruleId rule identifier
     * @return a future completed with {@code true} if the rule is enabled
     * @throws IllegalArgumentException if {@code kind} or {@code ruleId} is {@code null} or blank
     * @throws MatrixException          if the rule is unknown or the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrulesglobalkindruleidenabled GET
     *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}/enabled
     */
    CompletableFuture<Boolean> isPushRuleEnabled(String kind, String ruleId);

    /**
     * Enables or disables a global push rule.
     *
     * @param kind    rule kind
     * @param ruleId  rule identifier
     * @param enabled whether the rule should be enabled
     * @return a future completed once the operation is done
     * @throws IllegalArgumentException if {@code kind} or {@code ruleId} is {@code null} or blank
     * @throws MatrixException          if the rule is unknown or the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3pushrulesglobalkindruleidenabled PUT
     *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}/enabled
     */
    CompletableFuture<Void> setPushRuleEnabled(String kind, String ruleId, boolean enabled);

    /**
     * Lists pushers registered to the authenticated account.
     *
     * @return a future completed with registered pushers
     * @throws MatrixException if the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushers GET /_matrix/client/v3/pushers
     */
    CompletableFuture<List<Pusher>> getPushers();

    /**
     * Creates, updates, or removes a pusher according to the supplied pusher data.
     *
     * @param request pusher configuration
     * @return a future completed once the operation is done
     * @throws NullPointerException if {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3pushersset POST
     *       /_matrix/client/v3/pushers/set
     */
    CompletableFuture<Void> setPusher(SetPusherRequest request);

    /**
     * Retrieves notifications for the authenticated user.
     *
     * @param from  pagination token, or {@code null} to start from the most recent notification
     * @param limit maximum number of notifications, or {@code null} to let the homeserver choose
     * @param only  optional notification filter, or {@code null} to omit it
     * @return a future completed with notifications and pagination information
     * @throws MatrixException if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3notifications GET
     *       /_matrix/client/v3/notifications
     */
    CompletableFuture<NotificationsResponse> getNotifications(String from, Integer limit, String only);

    /**
     * Sends a receipt for an event in a room.
     *
     * @param roomId      room containing the event
     * @param receiptType receipt type, commonly {@code m.read}
     * @param eventId     event being acknowledged
     * @param threadId    optional thread identifier for a threaded receipt, or {@code null} for a room-level receipt
     * @return a future completed once the operation is done
     * @throws NullPointerException     if {@code roomId} or {@code eventId} is {@code null}
     * @throws IllegalArgumentException if {@code receiptType} is {@code null} or blank
     * @throws MatrixException          if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidreceiptreceipttypeeventid
     *       POST /_matrix/client/v3/rooms/{roomId}/receipt/{receiptType}/{eventId}
     */
    CompletableFuture<Void> sendReceipt(RoomId roomId, String receiptType, EventId eventId, String threadId);

    /**
     * Updates read markers for a room.
     *
     * @param roomId  room whose markers are updated
     * @param request marker positions and optional private read receipt
     * @return a future completed once the operation is done
     * @throws NullPointerException if {@code roomId} or {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidread_markers POST
     *       /_matrix/client/v3/rooms/{roomId}/read_markers
     */
    CompletableFuture<Void> setReadMarkers(RoomId roomId, SetReadMarkersRequest request);

    /**
     * Updates the authenticated user's typing notification for a room.
     *
     * @param roomId  room in which typing status is updated
     * @param request typing state and timeout
     * @return a future completed once the operation is done
     * @throws NullPointerException if {@code roomId} or {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidtypinguserid PUT
     *       /_matrix/client/v3/rooms/{roomId}/typing/{userId}
     */
    CompletableFuture<Void> setTyping(RoomId roomId, SetTypingRequest request);
}
