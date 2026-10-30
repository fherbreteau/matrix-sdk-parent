package io.github.fherbreteau.matrix_client.model.account;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;

/**
 * Request body of the registration of an account on the homeserver.
 * <p>
 * The endpoint uses the User-Interactive Authentication API, except for guest accounts. When registering a guest
 * account, the server ignores every field except {@code initialDeviceDisplayName}.
 * <p>
 * An application service registers a user of its namespace without password by authenticating with its {@code as_token}
 * and setting {@code type} to {@code m.login.application_service}. Since Matrix v1.17, it must then set
 * {@code inhibitLogin} to {@code true} on a server that does not support the legacy authentication API.
 *
 * @param auth                     the User-Interactive Authentication data authenticating this registration request
 *                                     (not the way the new user will authenticate); {@code null} for the first attempt
 * @param deviceId                 the ID of the device to log in with; {@code null} to let the server generate one. An
 *                                     ID that does not match a known device creates a new device with that ID.
 * @param inhibitLogin             whether the server must not return an access token and a device ID, so that the
 *                                     registration does not log the user in; {@code null} for the specification
 *                                     default, {@code false}
 * @param initialDeviceDisplayName the display name of the device, ignored if the device already exists; {@code null}
 *                                     for none
 * @param password                 the password of the new account; {@code null} for none
 * @param refreshToken             whether the client supports refresh tokens; {@code null} for the specification
 *                                     default, {@code false}
 * @param type                     the login type {@code m.login.application_service}, only for an application service
 *                                     registering a user of its namespace; {@code null} otherwise. This field is
 *                                     defined by the Application Service API, not by the request schema of the
 *                                     Client-Server API.
 * @param username                 the basis for the localpart of the new user ID; the server may map it, so the
 *                                     localpart of the registered user ID may differ. {@code null} to let the server
 *                                     generate a localpart.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3register POST /_matrix/client/v3/register
 * @spec https://spec.matrix.org/v1.19/application-service-api/#server-admin-style-permissions Server admin style
 *       permissions
 * @matrix.changed v1.17 Application services registering a user on a server without the legacy authentication API must
 *                 set {@code inhibit_login} to {@code true}, otherwise the server answers
 *                 {@code M_APPSERVICE_LOGIN_UNSUPPORTED}.
 */
public record RegisterRequest(AuthenticationData auth, DeviceId deviceId, Boolean inhibitLogin,
        String initialDeviceDisplayName, String password, Boolean refreshToken, String type, String username) {
}
