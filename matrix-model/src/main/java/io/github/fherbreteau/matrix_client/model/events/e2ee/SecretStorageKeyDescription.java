package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;

/**
 * Description of a secret storage key, the content of the {@code m.secret_storage.key.<key ID>} global account data
 * event. The key itself is never stored on the server: the description tells clients how to use it, how to derive it
 * from a passphrase, and how to check that a key entered by the user is the right one.
 * <p>
 * This record does not implement {@link EventContent}: its event type contains the key ID, which is not part of the
 * content. Use {@link #eventType(String)} to build it.
 * <p>
 * The specification defines this content in the text of the Secrets module, without an event schema. The fields other
 * than {@code name}, {@code algorithm} and {@code passphrase} depend on the algorithm; {@code iv} and {@code mac} are
 * those of {@link #AES_HMAC_SHA2}, the only algorithm defined.
 *
 * @param algorithm       the encryption algorithm of the key, for example {@link #AES_HMAC_SHA2}; never {@code null}
 * @param iv              for {@link #AES_HMAC_SHA2}, the 16-byte initialization vector of the key check, encoded in
 *                            base64 (unpadded, or padded by some implementations); {@code null} if absent, in which
 *                            case clients must assume the key is valid
 * @param mac             for {@link #AES_HMAC_SHA2}, the MAC of 32 bytes of 0 encrypted with the key, encoded in base64
 *                            (unpadded, or padded by some implementations); {@code null} if absent, in which case
 *                            clients must assume the key is valid
 * @param name            the name of the key; {@code null} if absent, in which case clients may use a generic name
 * @param passphrase      how to derive the key from a passphrase entered by the user; {@code null} if the key is not
 *                            derived from a passphrase. The generic key description of the specification gives this
 *                            property the type {@code string}, but the {@code m.secret_storage.v1.aes-hmac-sha2} key
 *                            description and the section on deriving keys describe an object.
 * @param otherProperties the other keys of the description, which depend on the algorithm; never {@code null} once
 *                            decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-storage Key storage
 * @spec https://spec.matrix.org/v1.19/client-server-api/#msecret_storagev1aes-hmac-sha2
 *       m.secret_storage.v1.aes-hmac-sha2 key description
 * @spec https://spec.matrix.org/v1.19/client-server-api/#deriving-keys-from-passphrases Deriving keys from passphrases
 */
public record SecretStorageKeyDescription(String algorithm, String iv, String mac, String name, Passphrase passphrase,
        Map<String, Object> otherProperties) {

    /** Prefix of the event type of a key description, followed by the key ID. */
    public static final String TYPE_PREFIX = "m.secret_storage.key.";

    /** Secret storage algorithm using AES-CTR-256 and HMAC-SHA-256, the only one the specification defines. */
    public static final String AES_HMAC_SHA2 = "m.secret_storage.v1.aes-hmac-sha2";

    /** Passphrase derivation algorithm using PBKDF2 with SHA-512, the only one the specification defines. */
    public static final String PBKDF2 = "m.pbkdf2";

    /**
     * Creates a key description.
     *
     * @param algorithm       the encryption algorithm of the key
     * @param iv              the initialization vector of the key check, or {@code null}
     * @param mac             the MAC of the key check, or {@code null}
     * @param name            the name of the key, or {@code null}
     * @param passphrase      how to derive the key from a passphrase, or {@code null}
     * @param otherProperties the other keys of the description
     * @throws NullPointerException if {@code algorithm} is {@code null}
     */
    public SecretStorageKeyDescription {
        otherProperties = ModelValues.immutableValue(otherProperties);

        requireNonNull(algorithm);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Returns the account data event type of the description of a key.
     *
     * @param keyId the ID of the key
     * @return {@code m.secret_storage.key.<key ID>}
     * @throws NullPointerException if {@code keyId} is {@code null}
     */
    public static String eventType(String keyId) {
        return TYPE_PREFIX + requireNonNull(keyId);
    }

    /**
     * How to derive a secret storage key from a passphrase entered by the user. The properties other than
     * {@code algorithm} depend on the algorithm; {@code salt}, {@code iterations} and {@code bits} are those of
     * {@link SecretStorageKeyDescription#PBKDF2}, the only algorithm defined.
     *
     * @param algorithm       the derivation algorithm, for example {@link SecretStorageKeyDescription#PBKDF2}; never
     *                            {@code null}
     * @param bits            for {@link SecretStorageKeyDescription#PBKDF2}, the number of bits to generate for the
     *                            key; {@code null} for the specification default, 256
     * @param iterations      for {@link SecretStorageKeyDescription#PBKDF2}, the number of PBKDF2 iterations; required
     *                            by that algorithm, {@code null} if absent
     * @param salt            for {@link SecretStorageKeyDescription#PBKDF2}, the PBKDF2 salt; required by that
     *                            algorithm, {@code null} if absent
     * @param otherProperties the other keys of the object, which depend on the algorithm; never {@code null} once
     *                            decoded, possibly empty
     * @spec https://spec.matrix.org/v1.19/client-server-api/#deriving-keys-from-passphrases Deriving keys from
     *       passphrases
     */
    public record Passphrase(String algorithm, Integer bits, Integer iterations, String salt,
            Map<String, Object> otherProperties) {

        /**
         * Creates the passphrase derivation parameters of a key.
         *
         * @param algorithm       the derivation algorithm
         * @param bits            the number of bits to generate, or {@code null}
         * @param iterations      the number of iterations, or {@code null}
         * @param salt            the salt, or {@code null}
         * @param otherProperties the other keys of the object
         * @throws NullPointerException if {@code algorithm} is {@code null}
         */
        public Passphrase {
            requireNonNull(algorithm);
            otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
        }
    }
}
