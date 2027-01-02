package io.github.fherbreteau.matrix_client.model.auth;

import java.net.URI;

/**
 * Answer of the device authorization endpoint (RFC 8628): what the user must do on another device to sign this one in.
 * {@link #toString()} does not show the device code.
 *
 * @param deviceCode              the code with which the client polls the token endpoint
 * @param userCode                the code the user enters at {@code verificationUri}
 * @param verificationUri         the address the user opens
 * @param verificationUriComplete the address including the user code, for example for a QR code
 * @param expiresIn               the lifetime of both codes, in seconds
 * @param interval                the minimum delay between two polls, in seconds; 5 when absent
 * @spec https://spec.matrix.org/v1.19/client-server-api/#device-authorisation-flow Device authorisation flow
 * @matrix.added v1.18
 */
public record DeviceAuthorizationResponse(String deviceCode, String userCode, URI verificationUri,
        URI verificationUriComplete, Long expiresIn, Long interval) {

    @Override
    public String toString() {
        return "DeviceAuthorizationResponse[userCode=" + userCode + ", verificationUri=" + verificationUri
                + ", expiresIn=" + expiresIn + ", interval=" + interval + "]";
    }

}
