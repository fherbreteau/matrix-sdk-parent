package io.github.fherbreteau.matrix_client.model;

/**
 * Membership state of a user in a room, as carried by the {@code membership} field of an {@code m.room.member} state
 * event.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommember m.room.member
 */
public enum Membership {
    /** The user has been invited to the room ({@code invite}). */
    INVITE,
    /** The user has joined the room ({@code join}). */
    JOIN,
    /** The user has asked to join the room ({@code knock}). */
    KNOCK,
    /** The user has left the room, was kicked, or had their invite or knock rejected or withdrawn ({@code leave}). */
    LEAVE,
    /** The user has been banned from the room ({@code ban}). */
    BAN
}
