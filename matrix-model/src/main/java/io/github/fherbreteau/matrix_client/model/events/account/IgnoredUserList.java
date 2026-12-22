package io.github.fherbreteau.matrix_client.model.events.account;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.ignored_user_list} global account data event, which lists the users the user ignores. The
 * homeserver no longer sends the events of ignored users, except state events, nor their invites.
 *
 * @param ignoredUsers    the ignored users, each mapped to an empty object reserved for future enhancement; never
 *                            {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mignored_user_list m.ignored_user_list
 * @spec https://spec.matrix.org/v1.19/client-server-api/#ignoring-users Ignoring Users
 */
public record IgnoredUserList(Map<UserId, Map<String, Object>> ignoredUsers, Map<String, Object> otherProperties)
        implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.ignored_user_list";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, IgnoredUserList.class);
    }

    /**
     * Creates an ignored user list content.
     *
     * @param ignoredUsers    the ignored users
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code ignoredUsers} is {@code null}
     */
    public IgnoredUserList {
        ignoredUsers = ModelValues.immutableValue(requireNonNull(ignoredUsers));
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
