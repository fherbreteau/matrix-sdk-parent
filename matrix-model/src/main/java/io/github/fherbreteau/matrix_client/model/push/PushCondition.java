package io.github.fherbreteau.matrix_client.model.push;

import static java.util.Objects.requireNonNull;

/**
 * Condition that must hold for an event to match a push rule.
 *
 * @param kind    the kind of condition, such as {@code event_match}, {@code event_property_is},
 *                    {@code event_property_contains}, {@code contains_display_name}, {@code room_member_count} or
 *                    {@code sender_notification_permission}; unknown kinds never match
 * @param key     for {@code event_match}, {@code event_property_is} and {@code event_property_contains}, the
 *                    dot-separated path of the event field to match, such as {@code content.body}; for
 *                    {@code sender_notification_permission}, the key under {@code notifications} in the power levels
 *                    content; {@code null} for the other kinds
 * @param pattern for {@code event_match}, the glob-style pattern to match against; {@code null} for the other kinds
 * @param is      for {@code room_member_count}, a decimal integer optionally prefixed by {@code ==}, {@code <},
 *                    {@code >}, {@code >=} or {@code <=}; {@code null} for the other kinds
 * @param value   for {@code event_property_is} and {@code event_property_contains}, the non-compound canonical JSON
 *                    value to match against; {@code null} for the other kinds
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3pushrulesglobal_response-200_pushcondition
 *       Push rules PushCondition
 * @spec https://spec.matrix.org/v1.19/client-server-api/#conditions-1 Push rule conditions
 */
public record PushCondition(String kind, String key, String pattern, String is, PushValue value) {

    /**
     * Creates a push rule condition.
     *
     * @param kind    the kind of condition
     * @param key     the event field or power level key the condition applies to
     * @param pattern the glob-style pattern to match against
     * @param is      the room member count condition
     * @param value   the canonical JSON value to match against
     * @throws NullPointerException if {@code kind} is {@code null}
     */
    public PushCondition {
        requireNonNull(kind);
    }
}
