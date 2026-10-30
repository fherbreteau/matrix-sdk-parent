package io.github.fherbreteau.matrix_client.model.events.policy;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of a moderation policy rule, shared by the {@code m.policy.rule.user}, {@code m.policy.rule.room} and
 * {@code m.policy.rule.server} state events. The state key of a rule is an arbitrary string chosen by its sender.
 * <p>
 * The three event types have the same content and differ only by the kind of entity they affect, so each has its own
 * record, which tells its event type, and they share this interface. The interface is not dispatched on a content
 * field: the event type selects the record.
 * <p>
 * The specification only describes the data structures: how a rule is applied is left to the entity that subscribes to
 * the policy list.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#moderation-policy-lists Moderation policy lists
 */
public sealed interface PolicyRule extends StateEventContent permits PolicyRuleUser, PolicyRuleRoom, PolicyRuleServer {

    /**
     * The only recommendation defined by the specification: {@value}. The entities affected by the rule should be
     * banned from participation where possible.
     */
    String M_BAN = "m.ban";

    /**
     * Returns the entity affected by the rule, a glob-style pattern where {@code *} matches zero or more characters and
     * {@code ?} exactly one.
     *
     * @return the entity pattern; never {@code null}
     */
    String entity();

    /**
     * Returns the human-readable description of the recommendation.
     *
     * @return the reason; never {@code null}
     */
    String reason();

    /**
     * Returns the action the rule suggests to take. The specification only defines {@value #M_BAN}, without limiting
     * the set of values: other values are kept as they are.
     *
     * @return the recommendation; never {@code null}
     */
    String recommendation();

    /**
     * Returns the keys of the content that match no other component.
     *
     * @return the other keys; never {@code null} once decoded, possibly empty
     */
    Map<String, Object> otherProperties();
}
