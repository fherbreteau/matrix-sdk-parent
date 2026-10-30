package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.account.ThirdPartyIdentifier;

/**
 * Response body of the list of the third-party identifiers bound to the account.
 *
 * @param threepids the third-party identifiers
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3account3pid GET
 *       /_matrix/client/v3/account/3pid
 */
public record ThreePidsResponse(List<ThirdPartyIdentifier> threepids) {
}
