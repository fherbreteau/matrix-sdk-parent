package io.github.fherbreteau.matrix_client.model.events.account;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.push.PushRuleset;

/**
 * Content of an {@code m.push_rules} global account data event, which holds all the push rules of the user. The
 * homeserver sends it to every client of the user when the push rules change.
 *
 * @param global          the global ruleset; {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mpush_rules m.push_rules
 */
public record PushRules(PushRuleset global, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a PushRules value. */
    public PushRules {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.push_rules";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, PushRules.class);
    }

    /**
     * Returns the event type of this content.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }
}
