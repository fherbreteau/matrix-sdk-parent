package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.appservice.ApplicationService;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link ApplicationService}. Every operation returns without waiting for the network and gives
 * the result of the blocking form. The exceptions documented as thrown complete the returned future instead, and
 * cancelling a future cancels the request in flight.
 */
public interface AsyncApplicationService {

    /**
     * Returns the client acting as the {@code sender_localpart} user of the registration. No request is sent. The
     * operations which need the user ID of the sender read it from the homeserver on first use, with
     * {@code GET /_matrix/client/v3/account/whoami}.
     *
     * @return the client of the sender
     * @spec https://spec.matrix.org/v1.19/application-service-api/#identity-assertion Identity assertion
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3accountwhoami GET
     *       /_matrix/client/v3/account/whoami
     */
    AsyncMatrixClient senderClient();

    /**
     * Returns a client acting as a user of the application service namespaces. No request is sent, and the namespaces
     * are not checked locally: the homeserver refuses the requests of other users.
     * <p>
     * The server versions seen by this client are those of this user. They are read on first need, by the first
     * operation which depends on them or by {@link MatrixClient#serverVersions()}, with
     * {@code GET /_matrix/client/versions}, then shared by the clients of the same user. When they cannot be read, the
     * client uses those of the application service, logs a warning and reads them again on the next need.
     *
     * @param userId the user to act as
     * @return a new client for that user
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/application-service-api/#identity-assertion Identity assertion
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
     */
    AsyncMatrixClient client(UserId userId);

    /**
     * Returns a client acting as a device of a user of the application service namespaces. No request is sent. The
     * homeserver refuses an unknown device with {@code M_UNKNOWN_DEVICE}; a homeserver older than v1.17 may ignore the
     * device. The server versions are those of the user, as for {@link #client(UserId)}.
     *
     * @param userId   the user to act as
     * @param deviceId the device to act as
     * @return a new client for that device
     * @throws NullPointerException if {@code userId} or {@code deviceId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/application-service-api/#identity-assertion Identity assertion
     * @matrix.added v1.17
     */
    AsyncMatrixClient client(UserId userId, DeviceId deviceId);

    /**
     * Logs a user of the application service namespaces in with {@code m.login.application_service}, authenticated by
     * the {@code as_token}, and returns a regular client with the access token of the new session. That client sends no
     * {@code user_id}, and may change the account of the user as after a password login. It cannot set the time of an
     * event.
     * <p>
     * A refresh token is asked for, and used when the access token is refused. The server versions are read again for
     * this client only. The application owns the session: {@link MatrixClient#logout()} revokes its access token. As
     * with a password login, a request sent after a logout logs the user in again.
     * <p>
     * Without a device ID, each login creates a new device: give one to reuse a device.
     *
     * @param userId                   the user to log in
     * @param deviceId                 the device to log in with, or {@code null} to let the homeserver create one
     * @param initialDeviceDisplayName display name of the device if it is created, or {@code null}
     * @return a future completed with a new client with its own session
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the homeserver rejects the login, for example with {@code M_EXCLUSIVE}, or with
     *                                  {@code M_APPSERVICE_LOGIN_UNSUPPORTED} when it has no legacy authentication API
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3login POST /_matrix/client/v3/login
     * @spec https://spec.matrix.org/v1.19/application-service-api/#server-admin-style-permissions Server admin style
     *       permissions
     */
    CompletableFuture<AsyncMatrixClient> login(UserId userId, DeviceId deviceId, String initialDeviceDisplayName);

    /**
     * Creates a user of the application service namespaces, without logging it in.
     *
     * @param localpart localpart of the user to create
     * @return a future completed with the ID of the created user
     * @throws NullPointerException if {@code localpart} is {@code null}
     * @throws MatrixException      if the homeserver rejects the request, for example with {@code M_EXCLUSIVE} or
     *                                  {@code M_USER_IN_USE}, or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3register POST
     *       /_matrix/client/v3/register
     * @spec https://spec.matrix.org/v1.19/application-service-api/#server-admin-style-permissions Server admin style
     *       permissions
     */
    CompletableFuture<UserId> registerUser(String localpart);

    /**
     * Asks the homeserver to ping the application service, to check the connection from the homeserver to it.
     *
     * @param appserviceId  the {@code id} of the registration
     * @param transactionId a transaction ID sent back to the application service, or {@code null}
     * @return a future completed with the time the homeserver waited for the answer
     * @throws NullPointerException if {@code appserviceId} is {@code null}
     * @throws MatrixException      if the homeserver rejects the request or cannot reach the application service
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv1appserviceappserviceidping POST
     *       /_matrix/client/v1/appservice/{appserviceId}/ping
     */
    CompletableFuture<Duration> ping(String appserviceId, String transactionId);

    /**
     * Sets the visibility of a room in the room directory of a network of the application service.
     *
     * @param networkId  the protocol-specific network ID
     * @param roomId     the room
     * @param visibility whether the room is listed
     * @return a future completed once the operation is done
     * @throws NullPointerException if an argument is {@code null}
     * @throws MatrixException      if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3directorylistappservicenetworkidroomid
     *       PUT /_matrix/client/v3/directory/list/appservice/{networkId}/{roomId}
     */
    CompletableFuture<Void> publishRoom(String networkId, RoomId roomId, Visibility visibility);
}
