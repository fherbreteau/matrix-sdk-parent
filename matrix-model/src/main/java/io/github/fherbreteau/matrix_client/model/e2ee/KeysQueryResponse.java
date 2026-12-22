package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Response body of the download of the device identity keys and cross-signing keys of a set of users.
 * <p>
 * A user or device that the homeserver could reach but does not know is missing from the maps; no failure is recorded
 * for it.
 *
 * @param failures        the remote homeservers that could not be reached, mapped from server name to an error object;
 *                            {@code null} or empty when every server answered
 * @param deviceKeys      the queried devices, mapped from user ID to a map from device ID to the device information;
 *                            {@code null} when absent
 * @param masterKeys      the master cross-signing keys of the queried users, with the signatures the requesting user is
 *                            allowed to see, mapped from user ID; {@code null} when absent
 * @param selfSigningKeys the self-signing keys of the queried users, mapped from user ID; {@code null} when absent
 * @param userSigningKeys the user-signing key of the requesting user, present only when they queried their own devices,
 *                            mapped from user ID; {@code null} when absent
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysquery POST
 *       /_matrix/client/v3/keys/query
 */
public record KeysQueryResponse(Map<String, Map<String, Object>> failures,
        Map<UserId, Map<DeviceId, DeviceInformation>> deviceKeys, Map<UserId, CrossSigningKey> masterKeys,
        Map<UserId, CrossSigningKey> selfSigningKeys, Map<UserId, CrossSigningKey> userSigningKeys) {
    /** Creates a KeysQueryResponse value. */
    public KeysQueryResponse {
        failures = ModelValues.immutableValue(failures);
        deviceKeys = ModelValues.immutableValue(deviceKeys);
        masterKeys = ModelValues.immutableValue(masterKeys);
        selfSigningKeys = ModelValues.immutableValue(selfSigningKeys);
        userSigningKeys = ModelValues.immutableValue(userSigningKeys);
    }

    /**
     * Identity keys of a device, as uploaded by the device, with the unsigned data added by the servers.
     *
     * @param userId     the user the device belongs to
     * @param deviceId   the device these keys belong to
     * @param algorithms the encryption algorithms supported by the device
     * @param keys       the public identity keys, keyed by {@code <algorithm>:<device_id>}
     * @param signatures the signatures of the device key object, mapped from user ID to a map from
     *                       {@code <algorithm>:<device_id>} to the signature
     * @param unsigned   the data added by intermediate servers, not covered by the signatures; {@code null} when absent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysquery_response-200_deviceinformation
     *       Keys query DeviceInformation
     */
    public record DeviceInformation(UserId userId, DeviceId deviceId, List<String> algorithms, Map<KeyId, String> keys,
            Map<UserId, Map<KeyId, String>> signatures, UnsignedDeviceInfo unsigned) {

        /**
         * Creates the information of a device.
         *
         * @param userId     the user the device belongs to
         * @param deviceId   the device these keys belong to
         * @param algorithms the encryption algorithms supported by the device
         * @param keys       the public identity keys
         * @param signatures the signatures of the device key object
         * @param unsigned   the unsigned data, or {@code null}
         * @throws NullPointerException if any component other than {@code unsigned} is {@code null}
         */
        public DeviceInformation {
            algorithms = ModelValues.immutableValue(algorithms);
            keys = ModelValues.immutableValue(keys);
            signatures = ModelValues.immutableValue(signatures);

            requireNonNull(userId);
            requireNonNull(deviceId);
            requireNonNull(algorithms);
            requireNonNull(keys);
            requireNonNull(signatures);
        }

        /**
         * Returns the signed identity keys of the device, without the unsigned data.
         *
         * @return the device keys, as uploaded by the device
         */
        public DeviceKeys toDeviceKeys() {
            return new DeviceKeys(userId, deviceId, algorithms, keys, signatures);
        }
    }

    /**
     * Data added to the device key information by intermediate servers, not covered by the signatures.
     *
     * @param deviceDisplayName the display name the user set on the device; {@code null} when absent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysquery_response-200_unsigneddeviceinfo
     *       Keys query UnsignedDeviceInfo
     */
    public record UnsignedDeviceInfo(String deviceDisplayName) {
    }
}
