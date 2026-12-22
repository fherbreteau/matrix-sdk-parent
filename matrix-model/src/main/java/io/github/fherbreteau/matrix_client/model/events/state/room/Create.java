package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of the {@code m.room.create} state event, the first event of a room, which sets its version, its type and its
 * creators. It cannot be changed. The state key is empty.
 * <p>
 * The room creators are the {@code sender} of the event, plus {@code additional_creators} from room version 12. The
 * {@code creator} key only exists in room versions 1 to 10; clients can rely on the {@code sender} in every room
 * version.
 * <p>
 * Redaction: up to room version 10, a redaction keeps only {@code creator}, so a redacted content has every other
 * component absent (in particular {@code room_version}, which must then not be read as its default {@code "1"}). From
 * room version 11, a redaction keeps the whole content.
 * <p>
 * When creating a room, this content is the {@code creation_content} of the request: the server overwrites
 * {@code creator} and {@code room_version}.
 *
 * @param additionalCreators the user IDs considered as room creators in addition to the {@code sender} of the event
 *                               ({@code additional_creators}); {@code null} when absent, and when absent or empty the
 *                               sender is the only creator. Only meaningful from room version 12: in room versions 1 to
 *                               11 the field serves no purpose, is not validated by servers and may hold any JSON
 *                               value, so clients should not parse it. In room version 12 and later, it is a JSON array
 *                               of user ID strings. Typed {@link Object} for that reason, so that an invalid value in
 *                               an older room never hides the rest of the content: the raw decoded value ({@link List}
 *                               of {@link String} in valid room version 12 rooms). Added in Matrix v1.16.
 * @param creator            the user who created the room; {@code null} when absent. Required in, and only present in,
 *                               room versions 1 to 10 (not checked, since the room version is not known here); removed
 *                               in room version 11, where the {@code sender} of the event must be used instead.
 * @param mFederate          whether users on other servers can join the room ({@code m.federate}); {@code null} for the
 *                               specification default, {@code true}
 * @param predecessor        the room this one replaces after a room upgrade; {@code null} if the room was not created
 *                               by an upgrade
 * @param roomVersion        the version of the room ({@code room_version}), an open set of identifiers; {@code null}
 *                               for the specification default, {@code "1"}
 * @param type               the room type, which denotes the intended function of the room outside of a conversation,
 *                               for example {@value #SPACE_ROOM_TYPE}; an open set of namespaced identifiers;
 *                               {@code null} for a regular room
 * @param otherProperties    the keys of the content that match no other component; never {@code null} once decoded,
 *                               possibly empty
 * @matrix.changed v1.16 Adds additional_creators for rooms using room version 12.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomcreate m.room.create
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom POST
 *       /_matrix/client/v3/createRoom
 */
public record Create(
        // Deliberately raw: in room versions 1 to 11, additional_creators "serves no purpose and is not validated"
        // (m.room.create.yaml), so any JSON value can appear, and a List<UserId> would turn the whole m.room.create
        // content, room version included, into an UnknownEventContent.
        Object additionalCreators, UserId creator, Boolean mFederate, PreviousRoom predecessor, String roomVersion,
        String type, Map<String, Object> otherProperties) implements StateEventContent {
    /** Creates a Create value. */
    public Create {
        additionalCreators = ModelValues.immutableValue(additionalCreators);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.create";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Create.class);
    }

    /** The room type of a space: {@value}. */
    public static final String SPACE_ROOM_TYPE = "m.space";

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
     * Reference to the room replaced by this one after a room upgrade ({@code predecessor}).
     * <p>
     * When joining the old room through this reference, clients should use the server name of the {@code sender} of the
     * {@code m.room.create} event as a {@code via} server.
     *
     * @param eventId the ID of the last known event in the old room ({@code event_id}); {@code null} when absent. When
     *                    absent, clients should look for the {@code m.room.tombstone} state event of the old room
     *                    instead. Changed in Matrix v1.16: deprecated and no longer required.
     * @param roomId  the ID of the old room ({@code room_id}); never {@code null}
     * @matrix.changed v1.16 Deprecates event_id and makes it optional.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomcreate m.room.create
     */
    public record PreviousRoom(EventId eventId, RoomId roomId) {

        /**
         * Creates a reference to the replaced room.
         *
         * @param eventId the ID of the last known event in the old room, or {@code null}
         * @param roomId  the ID of the old room
         * @throws NullPointerException if {@code roomId} is {@code null}
         */
        public PreviousRoom {
            requireNonNull(roomId);
        }
    }
}
