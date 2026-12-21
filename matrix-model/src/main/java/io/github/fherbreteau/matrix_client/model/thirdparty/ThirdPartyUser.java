package io.github.fherbreteau.matrix_client.model.thirdparty;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Third-party user, mapped to the Matrix user that represents it. The lookup endpoints return a JSON array of these
 * objects.
 *
 * @param userid   the Matrix user ID that represents the third-party user (JSON name {@code userid})
 * @param protocol the ID of the protocol the user belongs to
 * @param fields   the protocol-specific fields that identify the user
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyuserprotocol GET
 *       /_matrix/client/v3/thirdparty/user/{protocol}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyuser GET
 *       /_matrix/client/v3/thirdparty/user
 */
public record ThirdPartyUser(UserId userid, String protocol, Map<String, Object> fields) {

    /**
     * Creates a third-party user.
     *
     * @param userid   the Matrix user ID that represents the third-party user
     * @param protocol the ID of the protocol the user belongs to
     * @param fields   the protocol-specific fields that identify the user
     * @throws NullPointerException if any argument is {@code null}
     */
    public ThirdPartyUser {
        fields = ModelValues.immutableValue(fields);

        requireNonNull(userid);
        requireNonNull(protocol);
        requireNonNull(fields);
    }
}
