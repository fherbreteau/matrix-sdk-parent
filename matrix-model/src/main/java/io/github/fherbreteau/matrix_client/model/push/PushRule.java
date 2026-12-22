package io.github.fherbreteau.matrix_client.model.push;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;

/**
 * Push rule, which decides how the user is notified of the events it matches.
 *
 * @param actions    the actions to perform when the rule matches; never {@code null}
 * @param _default   whether this is a default rule of the server rather than a rule set explicitly (JSON name
 *                       {@code default})
 * @param enabled    whether the rule is enabled
 * @param ruleId     the ID of the rule, unique within its kind
 * @param conditions the conditions that must all hold for the rule to match, where an empty list always matches; only
 *                       for {@code override} and {@code underride} rules, {@code null} otherwise
 * @param pattern    the glob-style pattern to match against the body of the message; only for {@code content} rules,
 *                       {@code null} otherwise
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrulesglobalkindruleid GET
 *       /_matrix/client/v3/pushrules/global/{kind}/{ruleId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrulesglobal_response-200_pushrule Push
 *       rules PushRule
 * @spec https://spec.matrix.org/v1.19/client-server-api/#push-rules Push Rules
 */
public record PushRule(List<PushAction> actions, boolean _default, boolean enabled, String ruleId,
        List<PushCondition> conditions, String pattern) {

    /**
     * Creates a push rule.
     *
     * @param actions    the actions to perform when the rule matches
     * @param _default   whether this is a default rule of the server
     * @param enabled    whether the rule is enabled
     * @param ruleId     the ID of the rule
     * @param conditions the conditions that must all hold for the rule to match
     * @param pattern    the glob-style pattern of a {@code content} rule
     * @throws NullPointerException if {@code actions} or {@code ruleId} is {@code null}
     */
    public PushRule {
        actions = ModelValues.immutableValue(actions);
        conditions = ModelValues.immutableValue(conditions);

        requireNonNull(actions);
        requireNonNull(ruleId);
    }
}
