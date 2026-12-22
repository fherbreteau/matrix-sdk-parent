package io.github.fherbreteau.matrix_client.model.events.state.room;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.policy} state event, which designates the Policy Server of the room: a server that checks
 * every event (except this state event) before it reaches the room. The state key is empty.
 * <p>
 * If the event is not set, misses a required field, or names a server with no joined user in the room, the room does
 * not use a Policy Server. Users with the appropriate power level can disable the Policy Server by clearing this
 * content, without consulting it.
 *
 * @param publicKeys      the public keys of the Policy Server ({@code public_keys}); required by the specification, but
 *                            not checked because it was added after Matrix v1.10. Added in Matrix v1.18.
 * @param via             the server name of the Policy Server, which must have a joined user in the room; required by
 *                            the specification, but not checked because it was added after Matrix v1.10. Added in
 *                            Matrix v1.18.
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroompolicy m.room.policy
 * @matrix.added v1.18
 */
public record Policy(PublicKeys publicKeys, String via, Map<String, Object> otherProperties)
        implements StateEventContent {
    /** Creates a Policy value. */
    public Policy {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.policy";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Policy.class);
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

    /**
     * Public keys of a Policy Server, encoded in unpadded Base64 and keyed by key algorithm.
     *
     * @param ed25519         the Ed25519 public key of the Policy Server; required by the specification, but not
     *                            checked because it was added after Matrix v1.10
     * @param otherProperties the public keys of the other key algorithms, keyed by algorithm; the specification allows
     *                            any algorithm with a string value. Never {@code null} once decoded, possibly empty.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroompolicy m.room.policy
     * @matrix.added v1.18
     */
    public record PublicKeys(String ed25519, Map<String, String> otherProperties) {
        /** Creates a PublicKeys value. */
        public PublicKeys {
            otherProperties = ModelValues.immutableValue(otherProperties);
        }

    }
}
