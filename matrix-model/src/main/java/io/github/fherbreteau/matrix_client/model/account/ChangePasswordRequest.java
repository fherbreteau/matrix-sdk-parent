package io.github.fherbreteau.matrix_client.model.account;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;

/**
 * Request body of the change of the password of an account. The endpoint uses the User-Interactive Authentication API
 * to check that the user owns the account.
 *
 * @param auth          the User-Interactive Authentication data; {@code null} for the first attempt
 * @param logoutDevices whether the other access tokens of the user, and their devices, are revoked when the password is
 *                          changed; {@code null} for the specification default, {@code true}
 * @param newPassword   the new password of the account; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3accountpassword POST
 *       /_matrix/client/v3/account/password
 */
public record ChangePasswordRequest(AuthenticationData auth, Boolean logoutDevices, String newPassword) {

    /**
     * Creates a password change request.
     *
     * @param auth          the User-Interactive Authentication data
     * @param logoutDevices whether the other sessions are revoked
     * @param newPassword   the new password
     * @throws NullPointerException if {@code newPassword} is {@code null}
     */
    public ChangePasswordRequest {
        requireNonNull(newPassword);
    }
}
