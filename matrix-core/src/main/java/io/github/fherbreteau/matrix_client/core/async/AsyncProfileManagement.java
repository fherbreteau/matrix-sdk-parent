package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.ProfileManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.profile.UserProfileResponse;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link ProfileManagement}. Every operation returns without waiting for the network and gives the
 * result of the blocking form. The exceptions documented as thrown complete the returned future instead, and cancelling
 * a future cancels the request in flight.
 */
public interface AsyncProfileManagement {

    /**
     * Retrieves the publicly visible profile fields for a user.
     *
     * @param userId user whose profile is requested
     * @return a future completed with profile fields available from the homeserver
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the user is unknown or the homeserver rejects the request, including for rate
     *                                  limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3profileuserid GET
     *       /_matrix/client/v3/profile/{userId}
     */
    CompletableFuture<UserProfileResponse> getProfile(UserId userId);

    /**
     * Retrieves one profile field as an untyped JSON value.
     *
     * @param userId  user whose profile field is requested
     * @param keyName name of the profile field
     * @return a future completed with decoded JSON value for the field
     * @throws NullPointerException if {@code userId} or {@code keyName} is {@code null}
     * @throws MatrixException      if the user or field is unknown or the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3profileuseridkeyname GET
     *       /_matrix/client/v3/profile/{userId}/{keyName}
     */
    CompletableFuture<Object> getProfileKey(UserId userId, String keyName);

    /**
     * Sets one profile field for a user.
     *
     * @param userId  user whose profile field is updated
     * @param keyName name of the field to set
     * @param value   JSON-compatible value to store in the field
     * @return a future completed once the operation is done
     * @throws NullPointerException if {@code userId} or {@code keyName} is {@code null}
     * @throws MatrixException      if the user is unknown, the field cannot be changed, or the homeserver rejects the
     *                                  request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3profileuseridkeyname PUT
     *       /_matrix/client/v3/profile/{userId}/{keyName}
     */
    CompletableFuture<Void> setProfileKey(UserId userId, String keyName, Object value);

    /**
     * Deletes one profile field for a user.
     *
     * @param userId  user whose profile field is deleted
     * @param keyName name of the field to delete
     * @return a future completed once the operation is done
     * @throws NullPointerException if {@code userId} or {@code keyName} is {@code null}
     * @throws MatrixException      if the user or field is unknown or the homeserver rejects the request, including for
     *                                  rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3profileuseridkeyname DELETE
     *       /_matrix/client/v3/profile/{userId}/{keyName}
     */
    CompletableFuture<Void> deleteProfileKey(UserId userId, String keyName);
}
