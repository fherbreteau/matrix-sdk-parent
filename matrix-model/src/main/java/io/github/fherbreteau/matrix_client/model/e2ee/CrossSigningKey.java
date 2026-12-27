package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Public key used for cross-signing: the master key, the self-signing key or the user-signing key of a user.
 *
 * @param userId     the user the key belongs to
 * @param usage      what the key is used for
 * @param keys       the public key, as a map with exactly one entry whose name is
 *                       {@code <algorithm>:<unpadded_base64_public_key>} and whose value is the unpadded base64 public
 *                       key
 * @param signatures the signatures of the key, mapped from user ID to a map from key signing identifier to the
 *                       signature; optional for the master key, the other keys must be signed by the master key of the
 *                       user. {@code null} when absent.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysdevice_signingupload_request_crosssigningkey
 *       Cross-signing upload CrossSigningKey
 * @spec https://spec.matrix.org/v1.19/client-server-api/#cross-signing Cross-signing
 */
public record CrossSigningKey(UserId userId, List<CrossSigningKeyUsage> usage, Map<KeyId, String> keys,
        Map<UserId, Map<KeyId, String>> signatures) implements Signed {

    /**
     * Creates a cross-signing key.
     *
     * @param userId     the user the key belongs to
     * @param usage      what the key is used for
     * @param keys       the public key
     * @param signatures the signatures of the key, or {@code null}
     * @throws NullPointerException if {@code userId}, {@code usage} or {@code keys} is {@code null}
     */
    public CrossSigningKey {
        usage = ModelValues.immutableValue(usage);
        keys = ModelValues.immutableValue(keys);
        signatures = ModelValues.immutableValue(signatures);

        requireNonNull(userId);
        requireNonNull(usage);
        requireNonNull(keys);
    }
}
