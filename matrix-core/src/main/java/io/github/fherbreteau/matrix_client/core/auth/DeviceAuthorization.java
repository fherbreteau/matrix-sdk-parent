package io.github.fherbreteau.matrix_client.core.auth;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.DeviceAuthorizationResponse;

/**
 * Device authorization grant waiting for the user.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#device-authorisation-flow Device authorisation flow
 * @matrix.added v1.18
 */
public interface DeviceAuthorization {

    /**
     * Returns what to show to the user: the address to open and the code to enter there.
     *
     * @return the answer of the device authorization endpoint
     */
    DeviceAuthorizationResponse response();

    /**
     * Returns the device that the authorization signs in.
     *
     * @return the device ID of the requested scope
     */
    DeviceId deviceId();

}
