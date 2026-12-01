package io.github.fherbreteau.matrix_client.core;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.admin.WhoIsResponse;

/**
 * Performs supported server-administration lookups and account moderation operations.
 *
 * <p>
 * Operations require an authenticated server administrator, except that the homeserver may permit a user to retrieve
 * their own {@code whois} information. Homeserver and transport failures are reported as {@link MatrixException}.
 */
public interface ServerAdminManagement {

    /**
     * Checks whether a server-local account is locked.
     *
     * @param userId account to check
     * @return {@code true} if the account is locked
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the caller lacks server-admin privileges, the account is invalid or unknown, or
     *                                  the homeserver rejects the request
     * @matrix.added v1.18
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1adminlockuserid GET
     *       /_matrix/client/v1/admin/lock/{userId}
     */
    boolean isLocked(UserId userId);

    /**
     * Sets whether a server-local account is locked.
     *
     * @param userId account to update
     * @param locked whether to lock the account
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the caller lacks server-admin privileges, the account is invalid or unknown, or
     *                                  the homeserver rejects the request
     * @matrix.added v1.18
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv1adminlockuserid PUT
     *       /_matrix/client/v1/admin/lock/{userId}
     */
    void setLocked(UserId userId, boolean locked);

    /**
     * Checks whether a server-local account is suspended.
     *
     * @param userId account to check
     * @return {@code true} if the account is suspended
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the caller lacks server-admin privileges, the account is invalid or unknown, or
     *                                  the homeserver rejects the request
     * @matrix.added v1.18
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1adminsuspenduserid GET
     *       /_matrix/client/v1/admin/suspend/{userId}
     */
    boolean isSuspended(UserId userId);

    /**
     * Sets whether a server-local account is suspended.
     *
     * @param userId    account to update
     * @param suspended whether to suspend the account
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the caller lacks server-admin privileges, the account is invalid or unknown, or
     *                                  the homeserver rejects the request
     * @matrix.added v1.18
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv1adminsuspenduserid PUT
     *       /_matrix/client/v1/admin/suspend/{userId}
     */
    void setSuspended(UserId userId, boolean suspended);

    /**
     * Retrieves session and connection information for a user when permitted by the homeserver.
     *
     * @param userId user whose sessions are queried
     * @return devices, sessions, and connection details reported by the homeserver
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the homeserver does not permit the lookup or otherwise rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3adminwhoisuserid GET
     *       /_matrix/client/v3/admin/whois/{userId}
     */
    WhoIsResponse getWhoIs(UserId userId);
}
