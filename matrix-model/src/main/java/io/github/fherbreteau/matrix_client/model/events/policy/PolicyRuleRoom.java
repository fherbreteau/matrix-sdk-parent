package io.github.fherbreteau.matrix_client.model.events.policy;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.policy.rule.room} state event, a moderation policy rule that affects room IDs and room
 * aliases. The state key is an arbitrary string chosen by the sender.
 *
 * @param entity          the entity affected by the rule, a room ID or room alias pattern (the subscriber resolves
 *                            aliases to room IDs if needed), where the glob characters {@code *} and {@code ?} match
 *                            zero or more characters and exactly one character respectively; never {@code null}
 * @param reason          the human-readable description of the recommendation; never {@code null}
 * @param recommendation  the action the rule suggests to take, an open set whose only value defined by the
 *                            specification is {@value PolicyRule#M_BAN}; never {@code null}
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mpolicyruleroom m.policy.rule.room
 */
public record PolicyRuleRoom(String entity, String reason, String recommendation, Map<String, Object> otherProperties)
        implements PolicyRule {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.policy.rule.room";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, PolicyRuleRoom.class);
    }

    /**
     * Creates the content of a room policy rule.
     *
     * @param entity          the entity affected by the rule
     * @param reason          the human-readable description of the recommendation
     * @param recommendation  the action the rule suggests to take
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code entity}, {@code reason} or {@code recommendation} is {@code null}
     */
    public PolicyRuleRoom {
        requireNonNull(entity);
        requireNonNull(reason);
        requireNonNull(recommendation);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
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
