package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.push.PushAction;

/**
 * Request and response body of the actions of a push rule.
 *
 * @param actions the actions of the push rule
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrulesglobalkindruleidactions GET
 *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}/actions
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3pushrulesglobalkindruleidactions PUT
 *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}/actions
 */
public record ActionsBody(List<PushAction> actions) {
}
