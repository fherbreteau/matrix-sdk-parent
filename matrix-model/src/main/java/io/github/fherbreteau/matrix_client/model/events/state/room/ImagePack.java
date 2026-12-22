package io.github.fherbreteau.matrix_client.model.events.state.room;

import java.net.URI;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.message.ImageInfo;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.image_pack} state event, which defines an image pack of the room: a named collection of
 * emoticons and stickers that room members can use. A room may hold several packs; the state key identifies each pack
 * in the room (an empty state key has no special meaning).
 * <p>
 * Image packs are not encrypted, even in encrypted rooms: the media they reference is visible to the homeserver.
 *
 * @param images          the images of the pack, keyed by shortcode; required by the specification, but not checked
 *                            because it was added after Matrix v1.10. Shortcodes should match the shortcode grammar (1
 *                            to 100 characters among ASCII letters, digits, {@code -} and {@code _}); clients should
 *                            still render images whose shortcode does not, so that users can correct them.
 * @param pack            the metadata of the pack as a whole; {@code null} when absent, in which case clients should
 *                            use the name and avatar of the room
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomimage_pack m.room.image_pack
 * @matrix.added v1.19
 */
public record ImagePack(Map<String, ImagePackImage> images, ImagePackMeta pack, Map<String, Object> otherProperties)
        implements StateEventContent {
    /** Creates a ImagePack value. */
    public ImagePack {
        images = ModelValues.immutableValue(images);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.image_pack";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, ImagePack.class);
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
     * Image available in an image pack.
     *
     * @param body a textual representation or description of the image, used as the {@code alt} attribute when the
     *                 image is sent as an emoticon and as the {@code body} when it is sent as a sticker; {@code null}
     *                 when absent, in which case the shortcode is used
     * @param info the metadata of the image, with the same structure as the {@code info} of {@code m.sticker} events;
     *                 {@code null} when absent
     * @param url  the {@code mxc://} URI of the image; required by the specification, but not checked because it was
     *                 added after Matrix v1.10
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomimage_pack m.room.image_pack
     * @matrix.added v1.19
     */
    public record ImagePackImage(String body, ImageInfo info, URI url) {
    }

    /**
     * Metadata of an image pack as a whole.
     *
     * @param attribution an attribution text for the pack, for example to credit its original author or source;
     *                        {@code null} when absent
     * @param avatarUrl   the {@code mxc://} URI of the avatar of the pack ({@code avatar_url}); {@code null} when
     *                        absent, in which case the avatar of the room is used
     * @param displayName the display name of the pack ({@code display_name}); {@code null} when absent, in which case
     *                        the name of the room is used
     * @param usage       the intended usages of the pack; {@code null} or empty when absent, in which case every usage
     *                        is assumed. Clients should use it to choose the pickers that show the images of the pack.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomimage_pack m.room.image_pack
     * @matrix.added v1.19
     */
    public record ImagePackMeta(String attribution, URI avatarUrl, String displayName, List<Usage> usage) {
        /** Creates a ImagePackMeta value. */
        public ImagePackMeta {
            usage = ModelValues.immutableValue(usage);
        }

    }

    /**
     * Intended usage of an image pack. The specification defines a closed set of values.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomimage_pack m.room.image_pack
     * @matrix.added v1.19
     */
    public enum Usage implements ProtocolEnumValue {
        /** Images intended to be sent inline in messages ({@code emoticon}). */
        EMOTICON("emoticon"),
        /** Images intended to be sent as standalone {@code m.sticker} events ({@code sticker}). */
        STICKER("sticker");

        private final String wireValue;

        Usage(String wireValue) {
            this.wireValue = wireValue;
        }

        /**
         * Returns the exact protocol token.
         *
         * @return the protocol token
         */
        @Override
        public String wireValue() {
            return wireValue;
        }

    }
}
