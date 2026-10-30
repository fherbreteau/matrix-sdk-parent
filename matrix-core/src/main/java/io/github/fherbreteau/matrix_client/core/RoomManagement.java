package io.github.fherbreteau.matrix_client.core;

import java.beans.Visibility;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * RoomManagement
 */
public interface RoomManagement {

    RoomId roomId();

    void setAliasName(RoomAlias roomAlias);

    void deleteAlias(RoomAlias roomAlias);

    List<RoomAlias> getAliases();

    default void invite(UserId userId) {
        invite(userId, null);
    }

    void invite(UserId userId, String reason);

    default void join() {
        join((String) null);
    }

    default void join(String reason) {
        join(reason, null);
    }

    default void join(ThirdPartySigned thirdPartySigned) {
        join(null, thirdPartySigned);
    }

    void join(String reason, ThirdPartySigned thirdPartySigned);

    void forget();

    default void leave() {
        leave(null);
    }

    void leave(String reason);

    default void kick(UserId userId) {
        kick(userId, null);
    }

    void kick(UserId userId, String reason);

    default void ban(UserId userId) {
        ban(userId, null);
    }

    void ban(UserId userId, String reason);

    default void unban(UserId userId) {
        unban(userId, null);
    }

    void unban(UserId userId, String reason);

    Visibility getVisibility();

    void setVisibility(Visibility visibility);
}
