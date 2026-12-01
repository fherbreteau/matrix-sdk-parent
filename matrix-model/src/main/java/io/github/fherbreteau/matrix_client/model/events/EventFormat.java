package io.github.fherbreteau.matrix_client.model.events;

import java.util.Locale;

/**
 * Selects whether an SDK-serialized event is represented by its content alone or as a full event object.
 * <p>
 * This SDK serialization abstraction has no direct Matrix protocol counterpart and does not define Matrix event types.
 */
public enum EventFormat {
    /** Selects serialization of event content without the surrounding event fields. */
    CONTENT,
    /** Selects serialization of the complete event, including its surrounding event fields. */
    EVENT;

    /**
     * Provides this format's lowercase enum name using the root locale.
     *
     * @return the lowercase enum name, independent of the default locale
     */
    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
