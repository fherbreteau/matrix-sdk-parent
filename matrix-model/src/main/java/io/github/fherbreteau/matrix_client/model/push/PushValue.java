package io.github.fherbreteau.matrix_client.model.push;

import static java.util.Objects.requireNonNull;

/**
 * Non-compound JSON value used by push rules: the {@code value} of an {@code event_property_is} or
 * {@code event_property_contains} condition, and the {@code value} of a {@code set_tweak} action. Each implementation
 * holds one JSON type.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#conditions-1 Push rule conditions
 * @spec https://spec.matrix.org/v1.19/client-server-api/#actions Push rule actions
 */
public sealed interface PushValue
        permits PushValue.StringValue, PushValue.IntegerValue, PushValue.BooleanValue, PushValue.NullValue {

    /**
     * JSON string.
     *
     * @param value the string; never {@code null}
     */
    record StringValue(String value) implements PushValue {

        /**
         * Creates a string value.
         *
         * @param value the string
         * @throws NullPointerException if {@code value} is {@code null}
         */
        public StringValue {
            requireNonNull(value);
        }
    }

    /**
     * JSON integer. Canonical JSON limits it to the range {@code [-(2**53)+1, (2**53)-1]}.
     *
     * @param value the integer
     * @spec https://spec.matrix.org/v1.19/appendices/#canonical-json Canonical JSON
     */
    record IntegerValue(long value) implements PushValue {
    }

    /**
     * JSON boolean.
     *
     * @param value the boolean
     */
    record BooleanValue(boolean value) implements PushValue {
    }

    /**
     * JSON {@code null}, written explicitly. It is different from an absent value, which is a {@code null} reference in
     * the component that holds the {@link PushValue}.
     */
    record NullValue() implements PushValue {
    }
}
