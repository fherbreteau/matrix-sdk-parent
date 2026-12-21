package io.github.fherbreteau.matrix_client.model.events.message;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.Mentions;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.room.message} event with the {@code m.server_notice} message type, a notice sent by the
 * homeserver to a user, for example when a resource limit of the server is reached.
 * <p>
 * Server notices are only valid in the server notices room of the user, which the server tags with
 * {@code m.server_notice}; clients must ignore a server notice received in any other room. The active notices are the
 * pinned events of that room.
 *
 * @param adminContact     a URI giving a contact method for the server administrator, for example a {@code mailto:}
 *                             URI; required for {@link #USAGE_LIMIT_REACHED}, {@code null} if absent
 * @param body             a human-readable description of the notice; never {@code null}
 * @param limitType        the kind of usage limit the server has exceeded, for example {@link #MONTHLY_ACTIVE_USER};
 *                             required for {@link #USAGE_LIMIT_REACHED}, {@code null} if absent
 * @param mMentions        the users and room mentioned by the message ({@code m.mentions}); {@code null} if absent
 * @param mNewContent      for an edit, the raw content replacing the original message ({@code m.new_content});
 *                             {@code null} otherwise
 * @param mRelatesTo       the relationship of the message to another event ({@code m.relates_to}); {@code null} if
 *                             absent
 * @param msgtype          the message type, always {@value #MSGTYPE}
 * @param serverNoticeType the type of notice, for example {@link #USAGE_LIMIT_REACHED}; other types may be defined.
 *                             Never {@code null}.
 * @param otherProperties  the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommessagemserver_notice m.room.message m.server_notice
 * @spec https://spec.matrix.org/v1.19/client-server-api/#server-notices Server Notices
 */
public record ServerNoticeMessage(URI adminContact, String body, String limitType, Mentions mMentions,
        Map<String, Object> mNewContent, RelatesTo mRelatesTo, String msgtype, String serverNoticeType,
        Map<String, Object> otherProperties) implements RoomMessage {

    /** Message type of a server notice. */
    public static final String MSGTYPE = "m.server_notice";

    static {
        EventRegistrar.getInstance().registerMessage(TYPE, MSGTYPE, ServerNoticeMessage.class);
    }

    /**
     * Server notice type sent when the server has exceeded a limit that requires the intervention of its administrator;
     * {@code limitType} gives the kind of limit, and {@code adminContact} how to reach the administrator.
     */
    public static final String USAGE_LIMIT_REACHED = "m.server_notice.usage_limit_reached";

    /**
     * Usage limit reached when the number of users active in the last 30 days exceeds the maximum of the server; new
     * connections are refused.
     */
    public static final String MONTHLY_ACTIVE_USER = "monthly_active_user";

    /**
     * Creates a server notice.
     *
     * @param adminContact     the contact URI of the server administrator, or {@code null}
     * @param body             the description of the notice
     * @param limitType        the kind of usage limit exceeded, or {@code null}
     * @param mMentions        the mentions, or {@code null}
     * @param mNewContent      the replacement content of an edit, or {@code null}
     * @param mRelatesTo       the relationship to another event, or {@code null}
     * @param msgtype          the message type, which must be {@value #MSGTYPE}
     * @param serverNoticeType the type of notice
     * @param otherProperties  the other keys of the content
     * @throws NullPointerException     if {@code body} or {@code serverNoticeType} is {@code null}
     * @throws IllegalArgumentException if {@code msgtype} is not {@value #MSGTYPE}
     */
    public ServerNoticeMessage {
        requireNonNull(body);
        requireNonNull(serverNoticeType);
        if (!MSGTYPE.equals(msgtype)) {
            throw new IllegalArgumentException("msgtype must be " + MSGTYPE + ": " + msgtype);
        }
        mNewContent = mNewContent == null ? Map.of() : ModelValues.immutableValue(mNewContent);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Creates a server notice with the {@value #MSGTYPE} message type.
     *
     * @param adminContact     the contact URI of the server administrator, or {@code null}
     * @param body             the description of the notice
     * @param limitType        the kind of usage limit exceeded, or {@code null}
     * @param mMentions        the mentions, or {@code null}
     * @param mNewContent      the replacement content of an edit, or {@code null}
     * @param mRelatesTo       the relationship to another event, or {@code null}
     * @param serverNoticeType the type of notice
     * @param otherProperties  the other keys of the content
     * @throws NullPointerException if {@code body} or {@code serverNoticeType} is {@code null}
     */
    public ServerNoticeMessage(URI adminContact, String body, String limitType, Mentions mMentions,
            Map<String, Object> mNewContent, RelatesTo mRelatesTo, String serverNoticeType,
            Map<String, Object> otherProperties) {
        this(adminContact, body, limitType, mMentions, mNewContent, mRelatesTo, MSGTYPE, serverNoticeType,
                otherProperties);
    }
}
