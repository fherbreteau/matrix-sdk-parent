package io.github.fherbreteau.matrix_client.core;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.profile.UserProfileResponse;

/**
 * Reads and updates user profile fields.
 *
 * <p>
 * Profile reads are available without authentication where the homeserver permits them; updates and deletion require an
 * access token. Homeserver and transport failures are reported as {@link MatrixException}; rate-limited responses use
 * {@link RateLimitMatrixException}.
 */
public interface ProfileManagement {

    /**
     * Retrieves the publicly visible profile fields for a user.
     *
     * @param userId user whose profile is requested
     * @return profile fields available from the homeserver
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the user is unknown or the homeserver rejects the request, including for rate
     *                                  limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3profileuserid GET
     *       /_matrix/client/v3/profile/{userId}
     */
    UserProfileResponse getProfile(UserId userId);

    /**
     * Retrieves one profile field as an untyped JSON value.
     *
     * @param userId  user whose profile field is requested
     * @param keyName name of the profile field
     * @return decoded JSON value for the field
     * @throws NullPointerException if {@code userId} or {@code keyName} is {@code null}
     * @throws MatrixException      if the user or field is unknown or the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3profileuseridkeyname GET
     *       /_matrix/client/v3/profile/{userId}/{keyName}
     */
    Object getProfileKey(UserId userId, String keyName);

    /**
     * Sets one profile field for a user.
     *
     * @param userId  user whose profile field is updated
     * @param keyName name of the field to set
     * @param value   JSON-compatible value to store in the field
     * @throws NullPointerException if {@code userId} or {@code keyName} is {@code null}
     * @throws MatrixException      if the user is unknown, the field cannot be changed, or the homeserver rejects the
     *                                  request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3profileuseridkeyname PUT
     *       /_matrix/client/v3/profile/{userId}/{keyName}
     */
    void setProfileKey(UserId userId, String keyName, Object value);

    /**
     * Deletes one profile field for a user.
     *
     * @param userId  user whose profile field is deleted
     * @param keyName name of the field to delete
     * @throws NullPointerException if {@code userId} or {@code keyName} is {@code null}
     * @throws MatrixException      if the user or field is unknown or the homeserver rejects the request, including for
     *                                  rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3profileuseridkeyname DELETE
     *       /_matrix/client/v3/profile/{userId}/{keyName}
     */
    void deleteProfileKey(UserId userId, String keyName);
}
