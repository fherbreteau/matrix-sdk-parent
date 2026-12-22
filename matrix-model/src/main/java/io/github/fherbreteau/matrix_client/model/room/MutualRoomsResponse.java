package io.github.fherbreteau.matrix_client.model.room;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.RoomId;

/**
 * One page of the rooms that the authenticated user and another user have both joined.
 *
 * @param count     the total number of such rooms, even when {@code joined} only holds one page; may be inaccurate when
 *                      the server caches the result
 * @param joined    the rooms of this page where both users have a {@code join} membership
 * @param nextBatch the token to fetch the next page; {@code null} on the last page
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mutual_rooms GET
 *       /_matrix/client/v1/mutual_rooms
 * @matrix.added v1.19
 */
public record MutualRoomsResponse(int count, List<RoomId> joined, String nextBatch) {
    /** Creates a MutualRoomsResponse value. */
    public MutualRoomsResponse {
        joined = ModelValues.immutableValue(joined);
    }

}
