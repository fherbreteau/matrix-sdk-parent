package io.github.fherbreteau.matrix_client.model.events.presence;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.presence.Presence;

/**
 * Content of an {@code m.presence} event, which informs the client of a change of the presence state of a user. The
 * user is the {@code sender} of the event.
 *
 * @param avatarUrl       the {@code mxc://} URI of the current avatar of the user; {@code null} if none
 * @param currentlyActive whether the user is currently active; {@code null} if absent
 * @param displayname     the current display name of the user; {@code null} if none
 * @param lastActiveAgo   the time since the user last performed some action (milliseconds in JSON); {@code null} if
 *                            absent
 * @param presence        the presence state of the user; never {@code null}
 * @param statusMsg       a description that accompanies the presence state; {@code null} if none
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mpresence m.presence
 */
public record PresenceContent(URI avatarUrl, Boolean currentlyActive, String displayname, Duration lastActiveAgo,
        Presence presence, String statusMsg, Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.presence";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, PresenceContent.class);
    }

    /**
     * Creates a presence content.
     *
     * @param avatarUrl       the current avatar of the user
     * @param currentlyActive whether the user is currently active
     * @param displayname     the current display name of the user
     * @param lastActiveAgo   the time since the user last performed some action
     * @param presence        the presence state of the user
     * @param statusMsg       a description that accompanies the presence state
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code presence} is {@code null}
     */
    public PresenceContent {
        requireNonNull(presence);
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
