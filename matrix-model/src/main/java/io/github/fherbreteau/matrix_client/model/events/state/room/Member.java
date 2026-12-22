package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.member} state event, which sets the membership of a user in a room. The state key of the
 * event is the user ID of the member; it may differ from the {@code sender}, for example on an invite, a kick or a ban.
 * <p>
 * The previous membership is read from the {@code prev_content} of the event; when it is absent, the previous
 * membership is {@code leave}.
 * <p>
 * Redaction: a redaction keeps {@code membership} and, from room version 9, {@code join_authorised_via_users_server}.
 * From room version 11, it also keeps the {@code signed} key of {@code third_party_invite}, without its
 * {@code display_name}, which is why {@code displayName} is not checked.
 *
 * @param avatarUrl                    the {@code mxc://} URI of the avatar of the member ({@code avatar_url});
 *                                         {@code null} if none
 * @param displayname                  the display name of the member; {@code null} if absent or explicitly {@code null}
 * @param isDirect                     whether the room was created as a direct chat ({@code is_direct}), usually set on
 *                                         invites; {@code null} when absent
 * @param joinAuthorisedViaUsersServer on a join to a restricted room, a user of the homeserver that authorised the join
 *                                         ({@code join_authorised_via_users_server}); {@code null} when absent. The
 *                                         event must then be signed by the server of that user, so this field should be
 *                                         left out when copying the content into a later membership event (for example
 *                                         a profile update).
 * @param membership                   the membership state of the user; never {@code null}
 * @param reason                       the reason given by the user for the change, for example for a kick or a ban;
 *                                         {@code null} if none. Clients should not show it directly on invites, because
 *                                         of possible spam.
 * @param thirdPartyInvite             the third-party invite that this {@code invite} membership follows, sent as an
 *                                         {@code m.room.third_party_invite} event ({@code third_party_invite});
 *                                         {@code null} otherwise
 * @param otherProperties              the keys of the content that match no other component; never {@code null} once
 *                                         decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommember m.room.member
 */
public record Member(URI avatarUrl, String displayname, Boolean isDirect, UserId joinAuthorisedViaUsersServer,
        Membership membership, String reason, ThirdPartyInvite thirdPartyInvite, Map<String, Object> otherProperties)
        implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.member";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Member.class);
    }

    /**
     * Creates the content of a membership event.
     *
     * @param avatarUrl                    the avatar of the member, or {@code null}
     * @param displayname                  the display name of the member, or {@code null}
     * @param isDirect                     whether the room was created as a direct chat, or {@code null}
     * @param joinAuthorisedViaUsersServer the user whose homeserver authorised the join, or {@code null}
     * @param membership                   the membership state of the user
     * @param reason                       the reason given by the user for the change, or {@code null}
     * @param thirdPartyInvite             the third-party invite that this invite follows, or {@code null}
     * @param otherProperties              the keys of the content that match no other component
     * @throws NullPointerException if {@code membership} is {@code null}
     */
    public Member {
        requireNonNull(membership);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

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
     * Third-party invite that an {@code invite} membership follows ({@code third_party_invite}).
     *
     * @param displayName a name to display for the invited user instead of their third-party identifier
     *                        ({@code display_name}); {@code null} if absent. Required by the specification but not
     *                        checked: from room version 11, a redaction removes it and keeps only {@code signed}.
     * @param signed      the block signed by the identity server; never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommember m.room.member
     */
    public record ThirdPartyInvite(String displayName, SignedThirdPartyInvite signed) {

        /**
         * Creates a third-party invite.
         *
         * @param displayName a name to display for the invited user, or {@code null}
         * @param signed      the block signed by the identity server
         * @throws NullPointerException if {@code signed} is {@code null}
         */
        public ThirdPartyInvite {
            requireNonNull(signed);
        }
    }

    /**
     * Block of a third-party invite signed by the identity server, which homeservers use to verify the event. Clients
     * should ignore it.
     *
     * @param mxid       the user ID bound to the third-party identifier; never {@code null}
     * @param signatures the signatures of the identity server, keyed by identity server name, then by signing key ID,
     *                       with the unpadded Base64 signature as value; never {@code null}
     * @param token      the token generated by the identity server, which matches the state key of the
     *                       {@code m.room.third_party_invite} event; never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommember m.room.member
     * @spec https://spec.matrix.org/v1.19/appendices/#signing-json Signing JSON
     */
    public record SignedThirdPartyInvite(UserId mxid, Map<String, Map<KeyId, String>> signatures, String token) {

        /**
         * Creates the signed block of a third-party invite.
         *
         * @param mxid       the user ID bound to the third-party identifier
         * @param signatures the signatures of the identity server
         * @param token      the token generated by the identity server
         * @throws NullPointerException if any component is {@code null}
         */
        public SignedThirdPartyInvite {
            signatures = ModelValues.immutableValue(signatures);

            requireNonNull(mxid);
            requireNonNull(signatures);
            requireNonNull(token);
        }
    }
}
