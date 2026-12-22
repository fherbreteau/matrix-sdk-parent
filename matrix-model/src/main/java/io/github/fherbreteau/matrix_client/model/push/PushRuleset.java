package io.github.fherbreteau.matrix_client.model.push;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;

/**
 * Push rules of a ruleset, grouped by kind. Within each kind, rules are ordered from the most to the least important.
 * The only ruleset defined by the specification is {@code global}, which {@code GET /pushrules/} returns in the
 * {@code global} field of its response.
 *
 * @param content   the rules that match the body of messages; {@code null} if absent
 * @param override  the highest priority rules; {@code null} if absent
 * @param room      the rules that apply to all messages of a given room; {@code null} if absent
 * @param sender    the rules that apply to all messages of a given user; {@code null} if absent
 * @param underride the lowest priority rules; {@code null} if absent
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrulesglobal GET
 *       /_matrix/client/v3/pushrules/global/
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrules GET /_matrix/client/v3/pushrules/
 */
public record PushRuleset(List<PushRule> content, List<PushRule> override, List<PushRule> room, List<PushRule> sender,
        List<PushRule> underride) {
    /** Creates a PushRuleset value. */
    public PushRuleset {
        content = ModelValues.immutableValue(content);
        override = ModelValues.immutableValue(override);
        room = ModelValues.immutableValue(room);
        sender = ModelValues.immutableValue(sender);
        underride = ModelValues.immutableValue(underride);
    }

}
