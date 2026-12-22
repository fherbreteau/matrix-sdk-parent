package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.e2ee.SecretStorageKeyDescription;

/**
 * Event content of a type with a variable part, for example {@code m.secret_storage.key.<key ID>}, whose model record
 * does not implement {@link EventContent} because the variable part is not in the content. The full event type is kept
 * alongside the converted description.
 */
public record PrefixedEventContent(String type, SecretStorageKeyDescription description) implements EventContent {

    @Override
    public String eventType() {
        return type;
    }
}
