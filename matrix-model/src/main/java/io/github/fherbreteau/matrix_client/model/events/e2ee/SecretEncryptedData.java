package io.github.fherbreteau.matrix_client.model.events.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

/**
 * A secret encrypted with one secret storage key, a value of {@link StoredSecret#encrypted()}. Its fields depend on the
 * algorithm of the key, given by its {@link SecretStorageKeyDescription}; most algorithms are expected to have
 * {@code ciphertext} and {@code mac}.
 * <p>
 * For the {@value SecretStorageKeyDescription#AES_HMAC_SHA2} algorithm, the only one the specification defines,
 * {@code ciphertext}, {@code iv} and {@code mac} are required; they are not checked, since other algorithms may define
 * other fields.
 *
 * @param ciphertext      the encrypted data, encoded in base64 (unpadded, or padded by some implementations);
 *                            {@code null} if absent
 * @param iv              for {@value SecretStorageKeyDescription#AES_HMAC_SHA2}, the 16-byte initialization vector,
 *                            encoded in base64; {@code null} if absent
 * @param mac             the MAC that ensures the integrity of the data, encoded in base64; {@code null} if absent
 * @param otherProperties the other keys, which depend on the algorithm; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#secret-storage Secret storage
 * @spec https://spec.matrix.org/v1.19/client-server-api/#msecret_storagev1aes-hmac-sha2-1
 *       m.secret_storage.v1.aes-hmac-sha2 encrypted data
 */
public record SecretEncryptedData(String ciphertext, String iv, String mac, Map<String, Object> otherProperties) {
    /** Creates a SecretEncryptedData value. */
    public SecretEncryptedData {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

}
