package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

/**
 * Value of the {@code version} field of every VoIP event: the version of the VoIP specification the event follows. It
 * is a JSON string in the current version ({@code "1"}), so that experimental implementations can use non-integer
 * versions, and was the integer {@code 0} in the previous version, which clients must still accept. Each implementation
 * holds one JSON type.
 * <p>
 * Clients treat any value other than the integer {@code 0} or the string {@code "1"}, including the integer {@code 1},
 * as if it was the string {@code "1"}.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#common-fields Common Fields
 * @spec https://spec.matrix.org/v1.19/client-server-api/#voice-over-ip Voice over IP
 */
public sealed interface CallVersion permits CallVersion.StringVersion, CallVersion.IntegerVersion {

    /** Version {@code 0}, the integer used by calls of the previous version of the VoIP specification. */
    CallVersion V0 = new IntegerVersion(0);

    /** Version {@code "1"}, the string used by calls of the current version of the VoIP specification. */
    CallVersion V1 = new StringVersion("1");

    /**
     * Version written as a JSON string, such as {@code "1"}.
     *
     * @param value the version; never {@code null}
     */
    record StringVersion(String value) implements CallVersion {

        /**
         * Creates a string version.
         *
         * @param value the version
         * @throws NullPointerException if {@code value} is {@code null}
         */
        public StringVersion {
            requireNonNull(value);
        }
    }

    /**
     * Version written as a JSON integer, such as {@code 0}. Canonical JSON limits it to the range
     * {@code [-(2**53)+1, (2**53)-1]}.
     *
     * @param value the version
     * @spec https://spec.matrix.org/v1.19/appendices/#canonical-json Canonical JSON
     */
    record IntegerVersion(long value) implements CallVersion {
    }
}
