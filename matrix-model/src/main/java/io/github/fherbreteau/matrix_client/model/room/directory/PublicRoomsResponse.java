package io.github.fherbreteau.matrix_client.model.room.directory;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.room.RoomSummaryFields;
import io.github.fherbreteau.matrix_client.model.RoomAlias;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.List;

/**
 * One page of the published room directory of a server.
 *
 * @param chunk                  the rooms of this page; never {@code null}
 * @param prevBatch              the token to fetch the previous page; {@code null} on the first page
 * @param nextBatch              the token to fetch the next page; {@code null} on the last page
 * @param totalRoomCountEstimate an estimate of the total number of published rooms; {@code null} when the server does
 *                                   not provide one
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3publicrooms GET
 *       /_matrix/client/v3/publicRooms
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3publicrooms POST
 *       /_matrix/client/v3/publicRooms
 * @matrix.changed v1.19 Rooms are returned in an order defined by the server instead of largest first.
 */
public record PublicRoomsResponse(List<PublishedRoomsChunk> chunk, String prevBatch, String nextBatch,
        Integer totalRoomCountEstimate) {

    /**
     * Creates a page of the published room directory.
     *
     * @param chunk                  the rooms of this page
     * @param prevBatch              the token to fetch the previous page
     * @param nextBatch              the token to fetch the next page
     * @param totalRoomCountEstimate an estimate of the total number of published rooms
     * @throws NullPointerException if {@code chunk} is {@code null}
     */
    public PublicRoomsResponse {
        chunk = ModelValues.immutableValue(chunk);

        requireNonNull(chunk);
    }

    /**
     * Summary of a room published in the room directory.
     *
     * @param avatarUrl        the {@code mxc://} URI of the room avatar; {@code null} if none
     * @param canonicalAlias   the canonical alias of the room; {@code null} if none
     * @param guestCanJoin     whether guest users may join the room
     * @param joinRule         the join rule of the room, such as {@code public} or {@code knock}; {@code null} means
     *                             {@code public}
     * @param name             the name of the room; {@code null} if none
     * @param numJoinedMembers the number of members joined to the room
     * @param roomId           the ID of the room
     * @param roomType         the type of the room, from the {@code type} of its {@code m.room.create} event;
     *                             {@code null} for a room without a type
     * @param topic            the plain text topic of the room; {@code null} if none
     * @param worldReadable    whether the room history can be read without joining
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3publicrooms_response-200_publishedroomschunk
     *       PublishedRoomsChunk
     */
    public record PublishedRoomsChunk(URI avatarUrl, RoomAlias canonicalAlias, boolean guestCanJoin, String joinRule,
            String name, int numJoinedMembers, RoomId roomId, String roomType, String topic, boolean worldReadable)
            implements RoomSummaryFields {

        /**
         * Creates the summary of a published room.
         *
         * @param avatarUrl        the avatar of the room, or {@code null}
         * @param canonicalAlias   the canonical alias, or {@code null}
         * @param guestCanJoin     whether guest users may join
         * @param joinRule         the join rule, or {@code null}
         * @param name             the name, or {@code null}
         * @param numJoinedMembers the number of joined members
         * @param roomId           the ID of the room
         * @param roomType         the type of the room, or {@code null}
         * @param topic            the topic, or {@code null}
         * @param worldReadable    whether the history can be read without joining
         * @throws NullPointerException if {@code roomId} is {@code null}
         */
        public PublishedRoomsChunk {
            requireNonNull(roomId);
        }
    }
}
