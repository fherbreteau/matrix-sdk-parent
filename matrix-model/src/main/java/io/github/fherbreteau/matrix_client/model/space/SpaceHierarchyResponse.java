package io.github.fherbreteau.matrix_client.model.space;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.room.RoomSummaryFields;
import io.github.fherbreteau.matrix_client.model.events.StrippedChildStateEvent;
import io.github.fherbreteau.matrix_client.model.room.RoomEncryptionAlgorithm;

/**
 * One page of the rooms and spaces below a space, in depth-first order.
 *
 * @param nextBatch the token to pass as {@code from} to fetch the next page; {@code null} on the last page
 * @param rooms     the rooms of this page, the requested space first on the first page; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidhierarchy GET
 *       /_matrix/client/v1/rooms/{roomId}/hierarchy
 */
public record SpaceHierarchyResponse(String nextBatch, List<SpaceHierarchyRoomsChunk> rooms) {

    /**
     * Creates a page of the space hierarchy.
     *
     * @param nextBatch the token to fetch the next page
     * @param rooms     the rooms of this page
     * @throws NullPointerException if {@code rooms} is {@code null}
     */
    public SpaceHierarchyResponse {
        rooms = ModelValues.immutableValue(rooms);

        requireNonNull(rooms);
    }

    /**
     * Summary of a room of the space hierarchy, with the {@code m.space.child} events of the room when it is a space.
     *
     * @param allowedRoomIds   for a restricted room, the rooms whose members may join, from the join rules;
     *                             {@code null} or empty otherwise. Added in Matrix v1.15.
     * @param avatarUrl        the {@code mxc://} URI of the room avatar; {@code null} if none
     * @param canonicalAlias   the canonical alias of the room; {@code null} if none
     * @param childrenState    the {@code m.space.child} state events of the room, empty if the room is not a space;
     *                             never {@code null}
     * @param encryption       the encryption algorithm of the room; {@code null} if the room is not encrypted or the
     *                             server does not say. Added in Matrix v1.15.
     * @param guestCanJoin     whether guest users may join the room
     * @param joinRule         the join rule of the room, such as {@code public} or {@code knock}; {@code null} means
     *                             {@code public}
     * @param name             the name of the room; {@code null} if none
     * @param numJoinedMembers the number of members joined to the room
     * @param roomId           the ID of the room; never {@code null}
     * @param roomType         the type of the room, from the {@code type} of its {@code m.room.create} event, for
     *                             example {@code m.space}; {@code null} for a room without a type
     * @param roomVersion      the version of the room; {@code null} if not provided. Added in Matrix v1.15.
     * @param topic            the plain text topic of the room; {@code null} if none
     * @param worldReadable    whether the room history can be read without joining
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidhierarchy GET
     *       /_matrix/client/v1/rooms/{roomId}/hierarchy
     * @matrix.changed v1.15 Added {@code allowed_room_ids}, {@code encryption} and {@code room_version}.
     */
    public record SpaceHierarchyRoomsChunk(List<RoomId> allowedRoomIds, URI avatarUrl, RoomAlias canonicalAlias,
            List<StrippedChildStateEvent> childrenState, RoomEncryptionAlgorithm encryption, boolean guestCanJoin,
            String joinRule, String name, int numJoinedMembers, RoomId roomId, String roomType, String roomVersion,
            String topic, boolean worldReadable) implements RoomSummaryFields {

        /**
         * Creates the summary of a room of the space hierarchy.
         *
         * @param allowedRoomIds   the rooms whose members may join
         * @param avatarUrl        the URI of the room avatar
         * @param canonicalAlias   the canonical alias of the room
         * @param childrenState    the {@code m.space.child} state events of the room
         * @param encryption       the encryption algorithm of the room
         * @param guestCanJoin     whether guest users may join the room
         * @param joinRule         the join rule of the room
         * @param name             the name of the room
         * @param numJoinedMembers the number of members joined to the room
         * @param roomId           the ID of the room
         * @param roomType         the type of the room
         * @param roomVersion      the version of the room
         * @param topic            the plain text topic of the room
         * @param worldReadable    whether the room history can be read without joining
         * @throws NullPointerException if {@code childrenState} or {@code roomId} is {@code null}
         */
        public SpaceHierarchyRoomsChunk {
            allowedRoomIds = ModelValues.immutableValue(allowedRoomIds);
            childrenState = ModelValues.immutableValue(childrenState);

            requireNonNull(childrenState);
            requireNonNull(roomId);
        }
    }
}
