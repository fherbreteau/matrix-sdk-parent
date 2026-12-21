package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of the {@code m.secret_storage.default_key} global account data event, which marks one secret storage key as
 * the default key. The default key encrypts the secrets the user expects on all their clients, and clients try it first
 * to decrypt secrets.
 * <p>
 * The specification defines this event in the text of the Secrets module, without an event schema.
 *
 * @param key             the ID of the default key, whose description is stored in the
 *                            {@code m.secret_storage.key.<key ID>} account data (see
 *                            {@link SecretStorageKeyDescription}); never {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-storage Key storage
 */
public record SecretStorageDefaultKey(String key, Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.secret_storage.default_key";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, SecretStorageDefaultKey.class);
    }

    /**
     * Creates a default key content.
     *
     * @param key             the ID of the default key
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code key} is {@code null}
     */
    public SecretStorageDefaultKey {
        requireNonNull(key);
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
