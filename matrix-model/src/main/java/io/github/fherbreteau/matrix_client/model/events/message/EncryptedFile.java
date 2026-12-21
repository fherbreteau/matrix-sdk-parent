package io.github.fherbreteau.matrix_client.model.events.message;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Encrypted media file: its location in the content repository and the keys needed to decrypt it.
 *
 * @param hashes the hashes of the ciphertext, keyed by algorithm name; clients must support {@code sha256}, encoded in
 *                   unpadded base64. Never {@code null}.
 * @param iv     the 128-bit counter block used by AES-CTR, encoded in unpadded base64; never {@code null}
 * @param key    the key to decrypt the file; never {@code null}
 * @param url    the {@code mxc://} URI of the encrypted file; never {@code null}
 * @param v      the version of the encrypted attachment protocol, which must be {@code v2}; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#definition-encryptedfile EncryptedFile
 * @spec https://spec.matrix.org/v1.19/client-server-api/#sending-encrypted-attachments Sending encrypted attachments
 */
public record EncryptedFile(Map<String, String> hashes, String iv, Jwk key, URI url, String v) {

    /**
     * Creates an encrypted file.
     *
     * @param hashes the hashes of the ciphertext
     * @param iv     the counter block
     * @param key    the key to decrypt the file
     * @param url    the URI of the encrypted file
     * @param v      the version of the protocol
     * @throws NullPointerException if any component is {@code null}
     */
    public EncryptedFile {
        hashes = ModelValues.immutableValue(hashes);

        requireNonNull(hashes);
        requireNonNull(iv);
        requireNonNull(key);
        requireNonNull(url);
        requireNonNull(v);
    }

    /**
     * JSON Web Key (RFC 7517) that decrypts an encrypted file.
     *
     * @param alg    the algorithm, which must be {@code A256CTR}; never {@code null}
     * @param ext    whether the key is extractable, which must be {@code true} (W3C extension)
     * @param k      the key, encoded in URL-safe unpadded base64; never {@code null}
     * @param keyOps the key operations, which must contain at least {@code encrypt} and {@code decrypt}; never
     *                   {@code null}
     * @param kty    the key type, which must be {@code oct}; never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#definition-encryptedfile_jwk EncryptedFile JWK
     */
    public record Jwk(String alg, boolean ext, String k, List<String> keyOps, String kty) {

        /**
         * Creates a JSON Web Key.
         *
         * @param alg    the algorithm
         * @param ext    whether the key is extractable
         * @param k      the key
         * @param keyOps the key operations
         * @param kty    the key type
         * @throws NullPointerException if {@code alg}, {@code k}, {@code keyOps} or {@code kty} is {@code null}
         */
        public Jwk {
            keyOps = ModelValues.immutableValue(keyOps);

            requireNonNull(alg);
            requireNonNull(k);
            requireNonNull(keyOps);
            requireNonNull(kty);
        }
    }
}
