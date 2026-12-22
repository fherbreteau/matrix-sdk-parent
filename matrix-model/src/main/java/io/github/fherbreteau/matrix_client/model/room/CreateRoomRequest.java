package io.github.fherbreteau.matrix_client.model.room;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.StateEvent;
import io.github.fherbreteau.matrix_client.model.events.state.room.Create;
import io.github.fherbreteau.matrix_client.model.events.state.room.PowerLevels;
import io.github.fherbreteau.matrix_client.model.room.membership.Invite3pid;

/**
 * Request body of the creation of a new room. Every component is optional: {@code null} means absent.
 *
 * @param creationContent           extra keys, such as {@code m.federate}, added to the content of the
 *                                      {@code m.room.create} event; the server overwrites {@code creator} and
 *                                      {@code room_version}. {@code null} for none. Changed in Matrix v1.16: with the
 *                                      {@code trusted_private_chat} preset, the server should merge the invitees into
 *                                      {@code additional_creators}.
 * @param initialState              state events to set in the new room, which take precedence over the events set by
 *                                      the preset but are overridden by {@code name} and {@code topic}; {@code null}
 *                                      for none
 * @param invite                    the users to invite to the room; {@code null} for none
 * @param invite3pid                the users to invite through a third-party identifier ({@code invite_3pid});
 *                                      {@code null} for none
 * @param isDirect                  whether the server sets the {@code is_direct} flag on the {@code m.room.member}
 *                                      events of the invitees; {@code null} for the specification default,
 *                                      {@code false}
 * @param name                      the name of the room, sent as an {@code m.room.name} event; {@code null} for none
 * @param powerLevelContentOverride the power level content applied on top of the generated {@code m.room.power_levels}
 *                                      event content, as a raw event content; {@code null} to override nothing
 * @param preset                    the preset that sets the default join rules, history visibility and guest access;
 *                                      {@code null} to derive it from {@code visibility}
 * @param roomAliasName             the local part of the alias to create for the room on the same homeserver, which
 *                                      also becomes the canonical alias; {@code null} for none
 * @param roomVersion               the room version of the new room; {@code null} for the server default
 * @param topic                     the plain text topic of the room, sent as an {@code m.room.topic} event;
 *                                      {@code null} for none
 * @param visibility                the visibility of the room in the published room directory; {@code null} for the
 *                                      specification default, {@link Visibility#PRIVATE}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom POST
 *       /_matrix/client/v3/createRoom
 * @matrix.changed v1.16 With room version 12, the server merges the invitees of a {@code trusted_private_chat} room
 *                 into {@code additional_creators} and the initial power levels restrict room upgrades.
 */
public record CreateRoomRequest(Create creationContent, List<StateEvent> initialState, List<UserId> invite,
        List<Invite3pid> invite3pid, Boolean isDirect, String name, PowerLevels powerLevelContentOverride,
        Preset preset, String roomAliasName, String roomVersion, String topic, Visibility visibility) {
    /** Creates a CreateRoomRequest value. */
    public CreateRoomRequest {
        initialState = ModelValues.immutableValue(initialState);
        invite = ModelValues.immutableValue(invite);
        invite3pid = ModelValues.immutableValue(invite3pid);
    }

}
