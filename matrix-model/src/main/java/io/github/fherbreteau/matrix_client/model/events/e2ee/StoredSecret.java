package io.github.fherbreteau.matrix_client.model.events.e2ee;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;

/**
 * Content of a global account data event that holds a secret encrypted with one or more secret storage keys. The event
 * type is the name of the secret.
 * <p>
 * The specification defines the secrets {@code m.cross_signing.master}, {@code m.cross_signing.self_signing},
 * {@code m.cross_signing.user_signing} and {@code m.megolm_backup.v1}; other features and applications can store their
 * own secrets with the same structure, by implementing this interface.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#secret-storage Secret storage
 */
public interface StoredSecret extends EventContent {

    /**
     * Returns the encrypted secret, once per key it is encrypted with.
     *
     * @return the encrypted data, keyed by the ID of the secret storage key; never {@code null}
     */
    Map<String, SecretEncryptedData> encrypted();

    /**
     * Returns the keys of the content that match no field of the secret.
     *
     * @return the other keys; never {@code null} once decoded, possibly empty
     */
    Map<String, Object> otherProperties();
}
