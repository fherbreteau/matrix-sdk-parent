package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.ServerAdminManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.admin.WhoIsResponse;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link ServerAdminManagement}. Every operation returns without waiting for the network and gives
 * the result of the blocking form. The exceptions documented as thrown complete the returned future instead, and
 * cancelling a future cancels the request in flight.
 */
public interface AsyncServerAdminManagement {

    /**
     * Checks whether a server-local account is locked.
     *
     * @param userId account to check
     * @return a future completed with {@code true} if the account is locked
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the caller lacks server-admin privileges, the account is invalid or unknown, or
     *                                  the homeserver rejects the request
     * @matrix.added v1.18
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1adminlockuserid GET
     *       /_matrix/client/v1/admin/lock/{userId}
     */
    CompletableFuture<Boolean> isLocked(UserId userId);

    /**
     * Sets whether a server-local account is locked.
     *
     * @param userId account to update
     * @param locked whether to lock the account
     * @return a future completed once the operation is done
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the caller lacks server-admin privileges, the account is invalid or unknown, or
     *                                  the homeserver rejects the request
     * @matrix.added v1.18
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv1adminlockuserid PUT
     *       /_matrix/client/v1/admin/lock/{userId}
     */
    CompletableFuture<Void> setLocked(UserId userId, boolean locked);

    /**
     * Checks whether a server-local account is suspended.
     *
     * @param userId account to check
     * @return a future completed with {@code true} if the account is suspended
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the caller lacks server-admin privileges, the account is invalid or unknown, or
     *                                  the homeserver rejects the request
     * @matrix.added v1.18
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1adminsuspenduserid GET
     *       /_matrix/client/v1/admin/suspend/{userId}
     */
    CompletableFuture<Boolean> isSuspended(UserId userId);

    /**
     * Sets whether a server-local account is suspended.
     *
     * @param userId    account to update
     * @param suspended whether to suspend the account
     * @return a future completed once the operation is done
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the caller lacks server-admin privileges, the account is invalid or unknown, or
     *                                  the homeserver rejects the request
     * @matrix.added v1.18
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv1adminsuspenduserid PUT
     *       /_matrix/client/v1/admin/suspend/{userId}
     */
    CompletableFuture<Void> setSuspended(UserId userId, boolean suspended);

    /**
     * Retrieves session and connection information for a user when permitted by the homeserver.
     *
     * @param userId user whose sessions are queried
     * @return a future completed with devices, sessions, and connection details reported by the homeserver
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the homeserver does not permit the lookup or otherwise rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3adminwhoisuserid GET
     *       /_matrix/client/v3/admin/whois/{userId}
     */
    CompletableFuture<WhoIsResponse> getWhoIs(UserId userId);
}
