package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.UserDataManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.auth.LoginTokenResponse;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.account.Tag;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link UserDataManagement}. Every operation returns without waiting for the network and gives
 * the result of the blocking form. The exceptions documented as thrown complete the returned future instead, and
 * cancelling a future cancels the request in flight.
 */
public interface AsyncUserDataManagement {

    /**
     * Retrieves the authenticated user's account data of the given type.
     *
     * @param type event type of the account data
     * @return a future completed with raw account-data content represented as unknown event content
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code type} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3useruseridaccount_datatype GET
     *       /_matrix/client/v3/user/{userId}/account_data/{type}
     */
    CompletableFuture<EventContent> getAccountData(String type);

    /**
     * Sets account data for the authenticated user, replacing any existing content of the same event type.
     *
     * @param event account-data event content; its event type selects the account-data key
     * @return a future completed once the operation is done
     * @throws IllegalArgumentException if an unknown event content's declared type differs from its payload type
     * @throws MatrixException          if the homeserver rejects the request
     * @throws NullPointerException     if {@code event} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3useruseridaccount_datatype PUT
     *       /_matrix/client/v3/user/{userId}/account_data/{type}
     */
    CompletableFuture<Void> setAccountData(EventContent event);

    /**
     * Retrieves the authenticated user's account data for a room and event type.
     *
     * @param roomId room whose account data to retrieve
     * @param type   event type of the account data
     * @return a future completed with raw account-data content represented as unknown event content
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code roomId} or {@code type} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3useruseridroomsroomidaccount_datatype
     *       GET /_matrix/client/v3/user/{userId}/rooms/{roomId}/account_data/{type}
     */
    CompletableFuture<EventContent> getRoomAccountData(RoomId roomId, String type);

    /**
     * Sets account data for the authenticated user in a room, replacing any existing content of the same event type.
     *
     * @param roomId room whose account data to set
     * @param event  account-data event content; its event type selects the account-data key
     * @return a future completed once the operation is done
     * @throws IllegalArgumentException if an unknown event content's declared type differs from its payload type
     * @throws MatrixException          if the homeserver rejects the request
     * @throws NullPointerException     if {@code roomId} or {@code event} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3useruseridroomsroomidaccount_datatype
     *       PUT /_matrix/client/v3/user/{userId}/rooms/{roomId}/account_data/{type}
     */
    CompletableFuture<Void> setRoomAccountData(RoomId roomId, EventContent event);

    /**
     * Retrieves the authenticated user's tags for a room.
     *
     * @param roomId room whose tags to retrieve
     * @return a future completed with tags keyed by tag name
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code roomId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3useruseridroomsroomidtags GET
     *       /_matrix/client/v3/user/{userId}/rooms/{roomId}/tags
     */
    CompletableFuture<Map<String, Tag>> getRoomTags(RoomId roomId);

    /**
     * Adds or replaces a tag on a room for the authenticated user.
     *
     * @param roomId room to tag
     * @param tag    tag name
     * @param order  optional client-defined ordering value for the tag
     * @return a future completed once the operation is done
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code roomId} or {@code tag} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3useruseridroomsroomidtagstag PUT
     *       /_matrix/client/v3/user/{userId}/rooms/{roomId}/tags/{tag}
     */
    CompletableFuture<Void> addRoomTag(RoomId roomId, String tag, double order);

    /**
     * Removes a tag from a room for the authenticated user.
     *
     * @param roomId room from which to remove the tag
     * @param tag    tag name to remove
     * @return a future completed once the operation is done
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code roomId} or {@code tag} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3useruseridroomsroomidtagstag DELETE
     *       /_matrix/client/v3/user/{userId}/rooms/{roomId}/tags/{tag}
     */
    CompletableFuture<Void> removeRoomTag(RoomId roomId, String tag);

    /**
     * Requests a short-lived login token using user-interactive authentication.
     *
     * @param data authentication data for the request
     * @return a future completed with login token and its expiration details
     * @throws MatrixException      if the request fails or further authentication is required
     * @throws NullPointerException if {@code data} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv1loginget_token POST
     *       /_matrix/client/v1/login/get_token
     */
    CompletableFuture<LoginTokenResponse> getLoginToken(AuthenticationData data);

    /**
     * Retrieves the authenticated user's identifier and device identifier.
     *
     * @return a future completed with the current account information
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3accountwhoami GET
     *       /_matrix/client/v3/account/whoami
     */
    CompletableFuture<WhoAmIResponse> whoAmI();
}
