package io.github.fherbreteau.matrix_client.model.events.account;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.invite_permission_config} global account data event, which tells whether the user wants to
 * receive room invites. When invites are blocked, the homeserver rejects them with the {@code M_INVITE_BLOCKED} error
 * code and does not send them to the clients of the user. To stop blocking invites, clients set the same event without
 * {@code default_action}.
 *
 * @param defaultAction   {@link #BLOCK} when the user does not want to receive any room invite; {@code null} if absent.
 *                            An absent, invalid or unsupported value means that the user receives invites as normal, so
 *                            the value is kept as a string. Added in Matrix v1.18.
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#minvite_permission_config m.invite_permission_config
 * @spec https://spec.matrix.org/v1.19/client-server-api/#invite-permission Invite permission
 * @matrix.added v1.18
 */
public record InvitePermissionConfig(String defaultAction, Map<String, Object> otherProperties)
        implements EventContent {
    /** Creates a InvitePermissionConfig value. */
    public InvitePermissionConfig {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.invite_permission_config";

    /** Default action that blocks every room invite: {@value}. */
    public static final String BLOCK = "block";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, InvitePermissionConfig.class);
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
