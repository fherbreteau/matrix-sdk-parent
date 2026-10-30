package io.github.fherbreteau.matrix_client.model.room;

import java.net.URI;

import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;

/**
 * Fields shared by every summary of a room: the published room directory, the room summary and the space hierarchy. The
 * specification builds those summaries from a common definition; records cannot inherit from each other, so they
 * implement this interface instead.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3publicrooms_response-200_publishedroomschunk
 *       PublishedRoomsChunk
 */
public interface RoomSummaryFields {

    /**
     * Returns the avatar of the room.
     *
     * @return the {@code mxc://} URI of the room avatar; {@code null} if none
     */
    URI avatarUrl();

    /**
     * Returns the canonical alias of the room.
     *
     * @return the canonical alias; {@code null} if none
     */
    RoomAlias canonicalAlias();

    /**
     * Returns whether guest users may join the room.
     *
     * @return {@code true} if guest users may join
     */
    boolean guestCanJoin();

    /**
     * Returns the join rule of the room.
     *
     * @return the join rule, such as {@code public} or {@code knock}; {@code null} means {@code public}
     */
    String joinRule();

    /**
     * Returns the name of the room.
     *
     * @return the name; {@code null} if none
     */
    String name();

    /**
     * Returns the number of members joined to the room.
     *
     * @return the number of joined members
     */
    int numJoinedMembers();

    /**
     * Returns the ID of the room.
     *
     * @return the room ID
     */
    RoomId roomId();

    /**
     * Returns the type of the room, from the {@code type} of its {@code m.room.create} event.
     *
     * @return the room type; {@code null} for a room without a type
     */
    String roomType();

    /**
     * Returns the topic of the room.
     *
     * @return the plain text topic; {@code null} if none
     */
    String topic();

    /**
     * Returns whether the room history can be read without joining.
     *
     * @return {@code true} if the history is world readable
     */
    boolean worldReadable();
}
