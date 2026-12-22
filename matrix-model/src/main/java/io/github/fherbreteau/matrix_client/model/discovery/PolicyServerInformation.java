package io.github.fherbreteau.matrix_client.model.discovery;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

/**
 * Public keys of a Policy Server, published at {@code /.well-known/matrix/policy_server} on the server name of the
 * Policy Server. This endpoint is not necessarily served by the homeserver.
 *
 * @param publicKeys the unpadded base64-encoded public keys of the Policy Server, keyed by algorithm; contains at least
 *                       {@code ed25519}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixpolicy_server GET
 *       /.well-known/matrix/policy_server
 * @matrix.added v1.18
 */
public record PolicyServerInformation(Map<String, String> publicKeys) {
    /** Creates a PolicyServerInformation value. */
    public PolicyServerInformation {
        publicKeys = ModelValues.immutableValue(publicKeys);
    }

}