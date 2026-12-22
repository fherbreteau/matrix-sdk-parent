package io.github.fherbreteau.matrix_client.model.room;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.net.URI;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;

/**
 * Summary of a room, which a client can show before joining it.
 * <p>
 * The summary of a room where the user is invited or has knocked may be outdated, partial or missing, because the
 * server may not have access to the current state of the room.
 *
 * @param allowedRoomIds   for a restricted room, the rooms whose members may join, from the join rules; {@code null} or
 *                             empty otherwise
 * @param avatarUrl        the {@code mxc://} URI of the room avatar; {@code null} if none
 * @param canonicalAlias   the canonical alias of the room; {@code null} if none
 * @param encryption       the encryption algorithm of the room; {@code null} if the room is not encrypted or the server
 *                             does not say
 * @param guestCanJoin     whether guest users may join the room
 * @param joinRule         the join rule of the room, such as {@code public} or {@code knock}; {@code null} means
 *                             {@code public}
 * @param membership       the membership of the authenticated user in the room; {@code null} when the endpoint was
 *                             called without authentication
 * @param name             the name of the room; {@code null} if none
 * @param numJoinedMembers the number of members joined to the room
 * @param roomId           the ID of the room
 * @param roomType         the type of the room, from the {@code type} of its {@code m.room.create} event; {@code null}
 *                             for a room without a type
 * @param roomVersion      the version of the room; {@code null} if not provided
 * @param topic            the plain text topic of the room; {@code null} if none
 * @param worldReadable    whether the room history can be read without joining
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1room_summaryroomidoralias GET
 *       /_matrix/client/v1/room_summary/{roomIdOrAlias}
 * @matrix.added v1.15
 */
public record RoomSummaryResponse(List<RoomId> allowedRoomIds, URI avatarUrl, RoomAlias canonicalAlias,
        RoomEncryptionAlgorithm encryption, boolean guestCanJoin, String joinRule, Membership membership, String name,
        int numJoinedMembers, RoomId roomId, String roomType, String roomVersion, String topic, boolean worldReadable)
        implements RoomSummaryFields {
    /** Creates a RoomSummaryResponse value. */
    public RoomSummaryResponse {
        allowedRoomIds = ModelValues.immutableValue(allowedRoomIds);
    }

}
