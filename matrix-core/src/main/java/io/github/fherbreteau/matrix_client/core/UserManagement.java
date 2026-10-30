package io.github.fherbreteau.matrix_client.core;

import java.net.URI;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.account.RequestTokenResponse;
import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;

public interface UserManagement {

    LoginResponse register(String kind, AuthenticationData auth, String deviceId, boolean inhibitLogin,
            String initialDeviceDisplayName, String password, boolean refreshToken, String username);

    default LoginResponse registerUser(AuthenticationData auth, String deviceId, boolean inhibitLogin,
            String initialDeviceDisplayName, String password, boolean refreshToken, String username) {
        return register("user", auth, deviceId, inhibitLogin, initialDeviceDisplayName, password, refreshToken,
                username);
    }

    default LoginResponse registerGuest(AuthenticationData auth, String deviceId, boolean inhibitLogin,
            String initialDeviceDisplayName, String password, boolean refreshToken, String username) {
        return register("guest", auth, deviceId, inhibitLogin, initialDeviceDisplayName, password, refreshToken,
                username);
    }

    boolean checkAvailable(String username);

    RequestTokenResponse requestTokenForEmail(String clientSecret, EmailAddress email, String idAccessToken,
            String idServer, URI nextLink, int sendAttempt);

    RequestTokenResponse requestTokenForMsisdn(String clientSecret, String country, String phoneNumber,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt);

    void changePassword(AuthenticationData auth, boolean logoutDevices, String newPassword);

    RequestTokenResponse resetPasswordForEmail(String clientSecret, EmailAddress email, String idAccessToken,
            String idServer, URI nextLink, int sendAttempt);

    RequestTokenResponse resetPasswordForMsisdn(String clientSecret, String country, String phoneNumber,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt);

    String deactivateAccount(AuthenticationData auth, boolean erase, String idServer);
}
