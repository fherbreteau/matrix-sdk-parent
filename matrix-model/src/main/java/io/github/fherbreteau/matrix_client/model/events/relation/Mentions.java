package io.github.fherbreteau.matrix_client.model.events.relation;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Users and room mentioned by an event, the {@code m.mentions} object of its content. An event without this object
 * mentions nobody.
 *
 * @param room    {@code true} to mention the whole room, for an {@code @room} notification; {@code null} otherwise, as
 *                    the specification asks not to include it in that case
 * @param userIds the mentioned users; {@code null} or empty if none
 * @spec https://spec.matrix.org/v1.19/client-server-api/#user-and-room-mentions User and room mentions
 */
public record Mentions(Boolean room, List<UserId> userIds) {
    /** Creates a Mentions value. */
    public Mentions {
        userIds = ModelValues.immutableValue(userIds);
    }

}
