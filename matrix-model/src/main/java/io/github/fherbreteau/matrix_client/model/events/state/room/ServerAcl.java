package io.github.fherbreteau.matrix_client.model.events.state.room;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.server_acl} state event, which tells which servers may participate in the room. The state
 * key is empty.
 * <p>
 * The {@code allow} and {@code deny} lists hold case-insensitive glob patterns matched against server names without
 * their port. Servers apply them in this order: no event allows every server; an IP literal server name is denied when
 * {@code allow_ip_literals} is {@code false}; a server matching {@code deny} is denied; a server matching {@code allow}
 * is allowed; any other server is denied. The ACLs act at the network layer, not through the authorisation rules.
 * <p>
 * The specification treats a non-boolean {@code allow_ip_literals} as {@code true}; the event mapper converts such a
 * value to {@code true}.
 *
 * @param allow           the glob patterns of the servers allowed in the room; {@code null} for the specification
 *                            default, an empty list, which denies every server, including the sender's
 * @param allowIpLiterals whether server names that are IP address literals are allowed ({@code allow_ip_literals});
 *                            {@code null} for the specification default, {@code true}; {@code true} when the JSON value
 *                            is not a boolean. Setting it to {@code false} is strongly recommended.
 * @param deny            the glob patterns of the servers denied in the room; {@code null} for the specification
 *                            default, an empty list
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomserver_acl m.room.server_acl
 * @spec https://spec.matrix.org/v1.19/appendices/#glob-style-matching Glob-style matching
 */
public record ServerAcl(List<String> allow, Boolean allowIpLiterals, List<String> deny,
        Map<String, Object> otherProperties) implements StateEventContent {
    /** Creates a ServerAcl value. */
    public ServerAcl {
        allow = ModelValues.immutableValue(allow);
        deny = ModelValues.immutableValue(deny);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.server_acl";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, ServerAcl.class);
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
