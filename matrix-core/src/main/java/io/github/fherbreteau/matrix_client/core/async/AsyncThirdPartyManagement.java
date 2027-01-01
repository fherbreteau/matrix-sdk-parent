package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.ThirdPartyManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.thirdparty.Protocol;
import io.github.fherbreteau.matrix_client.model.thirdparty.ThirdPartyLocation;
import io.github.fherbreteau.matrix_client.model.thirdparty.ThirdPartyUser;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link ThirdPartyManagement}. Every operation returns without waiting for the network and gives
 * the result of the blocking form. The exceptions documented as thrown complete the returned future instead, and
 * cancelling a future cancels the request in flight.
 */
public interface AsyncThirdPartyManagement {

    /**
     * Lists third-party protocols supported by the homeserver.
     *
     * @return a future completed with protocols keyed by protocol identifier
     * @throws MatrixException if the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyprotocols GET
     *       /_matrix/client/v3/thirdparty/protocols
     */
    CompletableFuture<Map<String, Protocol>> getProtocols();

    /**
     * Retrieves a third-party protocol's metadata.
     *
     * @param protocol protocol identifier
     * @return a future completed with protocol metadata
     * @throws NullPointerException if {@code protocol} is {@code null}
     * @throws MatrixException      if the protocol is unknown or the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyprotocolprotocol GET
     *       /_matrix/client/v3/thirdparty/protocol/{protocol}
     */
    CompletableFuture<Protocol> getProtocol(String protocol);

    /**
     * Looks up third-party locations using protocol-specific fields.
     *
     * @param protocol protocol identifier
     * @param fields   protocol-specific search fields, or {@code null} to omit all fields
     * @return a future completed with matching third-party locations
     * @throws NullPointerException if {@code protocol} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartylocationprotocol GET
     *       /_matrix/client/v3/thirdparty/location/{protocol}
     */
    CompletableFuture<List<ThirdPartyLocation>> getLocations(String protocol, Map<String, String> fields);

    /**
     * Looks up third-party locations associated with a Matrix room alias.
     *
     * @param alias room alias to look up
     * @return a future completed with matching third-party locations
     * @throws NullPointerException if {@code alias} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartylocation GET
     *       /_matrix/client/v3/thirdparty/location
     */
    CompletableFuture<List<ThirdPartyLocation>> getLocations(RoomAlias alias);

    /**
     * Looks up third-party users using protocol-specific fields.
     *
     * @param protocol protocol identifier
     * @param fields   protocol-specific search fields, or {@code null} to omit all fields
     * @return a future completed with matching third-party users
     * @throws NullPointerException if {@code protocol} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyuserprotocol GET
     *       /_matrix/client/v3/thirdparty/user/{protocol}
     */
    CompletableFuture<List<ThirdPartyUser>> getUsers(String protocol, Map<String, String> fields);

    /**
     * Looks up third-party users associated with a Matrix user ID.
     *
     * @param userId Matrix user ID to look up
     * @return a future completed with matching third-party users
     * @throws NullPointerException if {@code userId} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyuser GET
     *       /_matrix/client/v3/thirdparty/user
     */
    CompletableFuture<List<ThirdPartyUser>> getUsers(UserId userId);
}
