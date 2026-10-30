package io.github.fherbreteau.matrix_client.model.push;

import static java.util.Objects.requireNonNull;

/**
 * Action performed when a push rule matches an event. An action without parameters is a JSON string; an action with
 * parameters is a JSON object whose key equal to the action name holds the main parameter.
 * <p>
 * The historical actions {@code dont_notify} and {@code coalesce} are not represented: the specification requires
 * clients to ignore them, so a JSON codec drops them from the actions it reads.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#actions Push rule actions
 */
public sealed interface PushAction permits PushAction.Notify, PushAction.SetTweak {

    /**
     * Generates a notification for the matching event; written as the JSON string {@code notify}.
     */
    record Notify() implements PushAction {
    }

    /**
     * Sets an entry of the {@code tweaks} sent to the push gateway; written as
     * {@code {"set_tweak": <tweak>, "value": <value>}}.
     *
     * @param setTweak the name of the tweak, such as {@code sound} or {@code highlight}; clients and push gateways may
     *                     agree on other tweaks
     * @param value    the value of the tweak, for example a {@link PushValue.StringValue} for {@code sound} or a
     *                     {@link PushValue.BooleanValue} for {@code highlight}; {@code null} when absent, which means
     *                     {@code true} for {@code highlight}
     */
    record SetTweak(String setTweak, PushValue value) implements PushAction {

        /**
         * Creates a {@code set_tweak} action.
         *
         * @param setTweak the name of the tweak
         * @param value    the value of the tweak, or {@code null}
         * @throws NullPointerException if {@code setTweak} is {@code null}
         */
        public SetTweak {
            requireNonNull(setTweak);
        }
    }
}
