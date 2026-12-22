package io.github.fherbreteau.matrix_client.model.events.message;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.relation.Mentions;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.sticker} event, a single sticker image displayed in the timeline without the controls of an
 * {@link ImageMessage}. Unlike media messages, the schema defines no encrypted {@code file}: the image is referenced by
 * its {@code url}.
 * <p>
 * A redacted sticker has an empty content: it does not fit this record and is returned by the mapper as an
 * {@link UnknownEventContent}.
 *
 * @param body            a textual representation or description of the sticker image, for example its alt text,
 *                            displayed for example as a tooltip; never {@code null}
 * @param info            metadata about the image, including a thumbnail used as a fallback by clients that do not
 *                            support stickers; never {@code null}, possibly with no field set
 * @param mMentions       the users and room mentioned by the event ({@code m.mentions}); {@code null} if absent
 * @param mNewContent     for an edit, the raw content replacing the original sticker ({@code m.new_content});
 *                            {@code null} otherwise
 * @param mRelatesTo      the relationship of the sticker to another event ({@code m.relates_to}), for example a reply
 *                            or a thread message; {@code null} if absent
 * @param url             the {@code mxc://} URI of the sticker image; never {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#msticker m.sticker
 * @spec https://spec.matrix.org/v1.19/client-server-api/#sticker-messages Sticker Messages
 */
public record Sticker(String body, ImageInfo info, Mentions mMentions, Map<String, Object> mNewContent,
        RelatesTo mRelatesTo, URI url, Map<String, Object> otherProperties) implements EventContent {

    /** Event type of a sticker. */
    public static final String TYPE = "m.sticker";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Sticker.class);
    }

    /**
     * Creates a sticker.
     *
     * @param body            the textual representation of the sticker
     * @param info            metadata about the image
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param url             the URI of the sticker image
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code body}, {@code info} or {@code url} is {@code null}
     */
    public Sticker {
        requireNonNull(body);
        requireNonNull(info);
        requireNonNull(url);
        mNewContent = mNewContent == null ? Map.of() : ModelValues.immutableValue(mNewContent);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Returns the event type of a sticker.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }
}
