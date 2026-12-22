package io.github.fherbreteau.matrix_client.model.push;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;

/**
 * Request body that creates or updates a push rule defined by the user. The kind and the ID of the rule are given in
 * the path of the request.
 *
 * @param actions    the actions to perform when the rule matches; never {@code null}
 * @param conditions the conditions that must all hold for the rule to match, where an empty list always matches; only
 *                       for {@code override} and {@code underride} rules, {@code null} otherwise
 * @param pattern    the glob-style pattern to match against; only for {@code content} rules, {@code null} otherwise
 * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3pushrulesglobalkindruleid PUT
 *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}
 */
public record SetPushRuleRequest(List<PushAction> actions, List<PushCondition> conditions, String pattern) {

    /**
     * Creates a push rule modification request.
     *
     * @param actions    the actions to perform when the rule matches
     * @param conditions the conditions that must all hold for the rule to match
     * @param pattern    the glob-style pattern of a {@code content} rule
     * @throws NullPointerException if {@code actions} is {@code null}
     */
    public SetPushRuleRequest {
        actions = ModelValues.immutableValue(actions);
        conditions = ModelValues.immutableValue(conditions);

        requireNonNull(actions);
    }
}
