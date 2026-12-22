package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.topic} state event, which sets a short message describing what is discussed in the room,
 * or other information about it. The state key is empty.
 * <p>
 * A room whose {@code topic} is absent, {@code null} or empty has no topic: an empty topic resets it. Absent and
 * {@code null} topics do not fit this record (the content is then an unknown content); an empty topic does. Clients
 * should limit the length of topics when entering and displaying them, ignore formatting such as headings, and sanitise
 * them against unsafe HTML.
 *
 * @param mTopic          the topic in several mimetypes ({@code m.topic}); {@code null} when absent. Added in Matrix
 *                            v1.15.
 * @param topic           the topic in plain text, which should duplicate the {@code text/plain} representation of
 *                            {@code m.topic} if any; never {@code null}, possibly empty
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomtopic m.room.topic
 * @matrix.changed v1.15 Added the {@code m.topic} content block, for rich text topics.
 */
public record Topic(TopicContentBlock mTopic, String topic, Map<String, Object> otherProperties)
        implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.topic";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Topic.class);
    }

    /**
     * Creates the content of a room topic event.
     *
     * @param mTopic          the topic in several mimetypes, or {@code null}
     * @param topic           the topic in plain text
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code topic} is {@code null}
     */
    public Topic {
        requireNonNull(topic);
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

    /**
     * Textual representation of the room topic in different mimetypes ({@code m.topic}).
     *
     * @param mText the ordered representations of the topic ({@code m.text}); receivers should use the first one they
     *                  understand. Senders should give at least one, including a plain text one. {@code null} when
     *                  absent.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomtopic m.room.topic
     * @matrix.added v1.15
     */
    public record TopicContentBlock(List<TextualRepresentation> mText) {
        /** Creates a TopicContentBlock value. */
        public TopicContentBlock {
            mText = ModelValues.immutableValue(mText);
        }

    }

    /**
     * Representation of a text in one mimetype, item of a text content block.
     *
     * @param body     the text; required by the specification, but not checked because it was added after Matrix v1.10.
     *                     Clients should validate and sanitise it as they do for rich message bodies.
     * @param mimetype the mimetype of the text, for example {@code text/html}; {@code null} for the specification
     *                     default, {@code text/plain}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomtopic m.room.topic
     * @matrix.added v1.15
     */
    public record TextualRepresentation(String body, String mimetype) {
    }
}
