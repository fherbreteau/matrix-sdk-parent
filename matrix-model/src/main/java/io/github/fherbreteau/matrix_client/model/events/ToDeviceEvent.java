package io.github.fherbreteau.matrix_client.model.events;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Event sent directly to the device of the client by another device, outside of any room.
 *
 * @param content the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
 * @param sender  the user who sent the event; never {@code null}
 * @param type    the event type, for example {@code m.room_key}; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_todevice /sync ToDevice
 * @spec https://spec.matrix.org/v1.19/client-server-api/#send-to-device-messaging Send-to-Device messaging
 */
public record ToDeviceEvent(Map<String, Object> content, UserId sender, String type) implements Event {

    /**
     * Creates an event.
     *
     * @param content the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
     * @param sender  the user who sent the event; never {@code null}
     * @param type    the event type, for example {@code m.room_key}; never {@code null}
     * @throws NullPointerException if {@code content}, {@code sender} or {@code type} is {@code null}
     */
    public ToDeviceEvent {
        content = ModelValues.immutableValue(content);

        requireNonNull(content);
        requireNonNull(sender);
        requireNonNull(type);
        content = ModelValues.immutableValue(content);
    }
}
