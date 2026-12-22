package io.github.fherbreteau.matrix_client.model.thirdparty;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.RoomAlias;

/**
 * Third-party location, mapped to the Matrix room that acts as a portal to it. The lookup endpoints return a JSON array
 * of these objects.
 *
 * @param alias    the alias of the Matrix portal room
 * @param protocol the ID of the protocol the location belongs to
 * @param fields   the protocol-specific fields that identify the location
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartylocationprotocol GET
 *       /_matrix/client/v3/thirdparty/location/{protocol}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartylocation GET
 *       /_matrix/client/v3/thirdparty/location
 */
public record ThirdPartyLocation(RoomAlias alias, String protocol, Map<String, Object> fields) {

    /**
     * Creates a third-party location.
     *
     * @param alias    the alias of the Matrix portal room
     * @param protocol the ID of the protocol the location belongs to
     * @param fields   the protocol-specific fields that identify the location
     * @throws NullPointerException if any argument is {@code null}
     */
    public ThirdPartyLocation {
        fields = ModelValues.immutableValue(fields);

        requireNonNull(alias);
        requireNonNull(protocol);
        requireNonNull(fields);
    }
}
