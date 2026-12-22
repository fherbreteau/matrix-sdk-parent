package io.github.fherbreteau.matrix_client.model.events.account;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.marked_unread} room account data event, which tells whether the user marked the room as unread
 * for later attention, independently of read receipts and of the fully read marker. Clients update it directly in the
 * room account data. When the event does not exist, clients behave as if {@code unread} was {@code false}.
 *
 * @param unread          whether the room is marked as unread; required by the specification, but not checked since the
 *                            event was added after v1.10, so {@code null} if absent. Added in Matrix v1.12.
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mmarked_unread m.marked_unread
 * @spec https://spec.matrix.org/v1.19/client-server-api/#unread-markers Unread markers
 * @matrix.added v1.12
 */
public record MarkedUnread(Boolean unread, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a MarkedUnread value. */
    public MarkedUnread {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.marked_unread";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, MarkedUnread.class);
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
