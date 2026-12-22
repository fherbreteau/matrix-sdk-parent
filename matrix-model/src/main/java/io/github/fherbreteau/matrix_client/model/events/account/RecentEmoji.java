package io.github.fherbreteau.matrix_client.model.events.account;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.recent_emoji} global account data event, which lets the clients of the user track the emoji
 * the user recently used, across devices.
 * <p>
 * When an emoji is used, the client moves or adds it to the beginning of the list and increments or initializes its
 * counter. Clients should limit the length of the list by dropping elements from its end (100 is recommended), must
 * keep the elements whose emoji they do not understand when modifying the list, and should remove the elements that do
 * not follow the schema, such as negative counters.
 *
 * @param recentEmoji     the recently used emoji, from the most to the least recently used; required by the
 *                            specification, but not checked since the event was added after v1.10, so {@code null} if
 *                            absent. Added in Matrix v1.18.
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mrecent_emoji m.recent_emoji
 * @spec https://spec.matrix.org/v1.19/client-server-api/#recently-used-emoji Recently used emoji
 * @matrix.added v1.18
 */
public record RecentEmoji(List<EmojiUsage> recentEmoji, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a RecentEmoji value. */
    public RecentEmoji {
        recentEmoji = ModelValues.immutableValue(recentEmoji);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.recent_emoji";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, RecentEmoji.class);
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
     * Usage of one emoji. Clients must preserve the elements they do not understand, so the object keeps its unknown
     * keys.
     *
     * @param emoji           the Unicode emoji; required by the specification, but not checked since the event was
     *                            added after v1.10, so {@code null} if absent. Added in Matrix v1.18.
     * @param total           the number of times the emoji has been used, non-negative and smaller than 2<sup>53</sup>;
     *                            required by the specification, but not checked since the event was added after v1.10,
     *                            so {@code null} if absent. Added in Matrix v1.18.
     * @param otherProperties the other keys of the object; never {@code null} once decoded, possibly empty
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mrecent_emoji m.recent_emoji
     * @matrix.added v1.18
     */
    public record EmojiUsage(String emoji, Long total, Map<String, Object> otherProperties) {
        /** Creates a EmojiUsage value. */
        public EmojiUsage {
            otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
        }

    }
}
