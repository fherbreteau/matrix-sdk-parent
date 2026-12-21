package io.github.fherbreteau.matrix_client.model.events.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.key_backup} global account data event, which holds the preference of the user about
 * server-side key backups. Clients that support key backup take it into account when the user signs in, and set it when
 * the user turns key backups on or off.
 *
 * @param enabled         {@code true} if the user chose to enable key backup, {@code false} if the user chose to
 *                            disable it; {@code null} if absent, in which case clients must ignore the event. Required
 *                            by the specification, but not checked since the event was added after Matrix v1.10. Added
 *                            in Matrix v1.19.
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @matrix.added v1.19
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkey_backup m.key_backup
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-backup-enabled-preference Key backup enabled preference
 */
public record KeyBackup(Boolean enabled, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a KeyBackup value. */
    public KeyBackup {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.key_backup";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, KeyBackup.class);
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
