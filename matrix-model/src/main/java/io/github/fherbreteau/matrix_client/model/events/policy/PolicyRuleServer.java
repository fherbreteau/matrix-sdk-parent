package io.github.fherbreteau.matrix_client.model.events.policy;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.policy.rule.server} state event, a moderation policy rule that affects servers. The state key
 * is an arbitrary string chosen by the sender.
 *
 * @param entity          the entity affected by the rule, a server name pattern, for example {@code *.example.org},
 *                            where the glob characters {@code *} and {@code ?} match zero or more characters and
 *                            exactly one character respectively; never {@code null}
 * @param reason          the human-readable description of the recommendation; never {@code null}
 * @param recommendation  the action the rule suggests to take, an open set whose only value defined by the
 *                            specification is {@value PolicyRule#M_BAN}; never {@code null}
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mpolicyruleserver m.policy.rule.server
 */
public record PolicyRuleServer(String entity, String reason, String recommendation, Map<String, Object> otherProperties)
        implements PolicyRule {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.policy.rule.server";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, PolicyRuleServer.class);
    }

    /**
     * Creates the content of a server policy rule.
     *
     * @param entity          the entity affected by the rule
     * @param reason          the human-readable description of the recommendation
     * @param recommendation  the action the rule suggests to take
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code entity}, {@code reason} or {@code recommendation} is {@code null}
     */
    public PolicyRuleServer {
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
