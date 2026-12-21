package io.github.fherbreteau.matrix_client.model.room.membership;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.UserId;

import static java.util.Objects.requireNonNull;

import java.util.Map;

/**
 * Proof, signed by an identity server, that the user joining a room is the one invited through a third-party
 * identifier. It is sent when joining a room after a third-party invite.
 *
 * @param mxid       the Matrix user ID of the invited user
 * @param sender     the Matrix user ID of the user who issued the invite
 * @param signatures the signatures of the whole signed object, keyed by server name then by signing key ID
 * @param token      the token of the third-party invite, which is the {@code state_key} of the third-party invite event
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias_request_third-party-signed
 *       Third-party Signed
 */
public record ThirdPartySigned(UserId mxid, UserId sender, Map<String, Map<String, String>> signatures, String token) {

    /**
     * Creates a third-party signed proof.
     *
     * @param mxid       the invited user
     * @param sender     the user who issued the invite
     * @param signatures the signatures of the object
     * @param token      the token of the third-party invite
     * @throws NullPointerException if any component is {@code null}
     */
    public ThirdPartySigned {
        signatures = ModelValues.immutableValue(signatures);

        requireNonNull(mxid);
        requireNonNull(sender);
        requireNonNull(signatures);
        requireNonNull(token);
    }
}
