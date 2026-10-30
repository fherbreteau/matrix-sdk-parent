package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Request and response body of the enabled state of a push rule.
 *
 * @param enabled whether the push rule is enabled
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrulesglobalkindruleidenabled GET
 *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}/enabled
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3pushrulesglobalkindruleidenabled PUT
 *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}/enabled
 */
public record EnabledBody(boolean enabled) {
}
