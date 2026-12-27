package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Identity keys of a device, published by the device for end-to-end encryption.
 *
 * @param userId     the user the device belongs to; must match the user ID used when logging in
 * @param deviceId   the device these keys belong to; must match the device ID used when logging in
 * @param algorithms the encryption algorithms supported by the device, for example {@code m.olm.v1.curve25519-aes-sha2}
 *                       and {@code m.megolm.v1.aes-sha2}
 * @param keys       the public identity keys, keyed by {@code <algorithm>:<device_id>}, each encoded as specified by
 *                       its key algorithm
 * @param signatures the signatures of the device key object, mapped from user ID to a map from
 *                       {@code <algorithm>:<device_id>} to the signature
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysupload_request_devicekeys Keys upload
 *       DeviceKeys
 * @spec https://spec.matrix.org/v1.19/client-server-api/#device-keys Device keys
 */
public record DeviceKeys(UserId userId, DeviceId deviceId, List<String> algorithms, Map<KeyId, String> keys,
        Map<UserId, Map<KeyId, String>> signatures) implements Signed {

    /**
     * Creates the identity keys of a device.
     *
     * @param userId     the user the device belongs to
     * @param deviceId   the device these keys belong to
     * @param algorithms the encryption algorithms supported by the device
     * @param keys       the public identity keys
     * @param signatures the signatures of the device key object
     * @throws NullPointerException if any component is {@code null}
     */
    public DeviceKeys {
        algorithms = ModelValues.immutableValue(algorithms);
        keys = ModelValues.immutableValue(keys);
        signatures = ModelValues.immutableValue(signatures);

        requireNonNull(userId);
        requireNonNull(deviceId);
        requireNonNull(algorithms);
        requireNonNull(keys);
        requireNonNull(signatures);
    }
}
