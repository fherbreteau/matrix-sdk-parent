package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of the {@code m.cross_signing.user_signing} global account data event, which stores the private part of the
 * user-signing key of the user, which signs other users' master keys, in secret storage. The key is encoded in base64
 * before being encrypted.
 * <p>
 * The specification defines this secret in the text of its module, without an event schema.
 *
 * @param encrypted       the encrypted secret, keyed by the ID of the secret storage key it is encrypted with; never
 *                            {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#cross-signing Cross-signing
 * @spec https://spec.matrix.org/v1.19/client-server-api/#secret-storage Secret storage
 */
public record CrossSigningUserSigning(Map<String, SecretEncryptedData> encrypted, Map<String, Object> otherProperties)
        implements StoredSecret {

    /** The event type of this content, which is also the name of the secret: {@value}. */
    public static final String TYPE = "m.cross_signing.user_signing";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CrossSigningUserSigning.class);
    }

    /**
     * Creates the content of the secret.
     *
     * @param encrypted       the encrypted secret, keyed by the ID of the secret storage key
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code encrypted} is {@code null}
     */
    public CrossSigningUserSigning {
        encrypted = ModelValues.immutableValue(requireNonNull(encrypted));
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Returns the event type of this content.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }
}
