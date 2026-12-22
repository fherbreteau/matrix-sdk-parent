package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.room_key_request} to-device event, which requests a room key from other devices, or cancels
 * such a request. It is sent unencrypted.
 *
 * @param action             whether the key is requested or the request cancelled; never {@code null}
 * @param body               the requested key; required when {@code action} is {@link RequestAction#REQUEST},
 *                               {@code null} if absent
 * @param requestId          the random identifier of the request, reused when the key is requested again and to cancel
 *                               the request; never {@code null}
 * @param requestingDeviceId the device requesting the key; never {@code null}
 * @param otherProperties    the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroom_key_request m.room_key_request
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-requests Key requests
 */
public record RoomKeyRequest(RequestAction action, RequestedKeyInfo body, String requestId, DeviceId requestingDeviceId,
        Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room_key_request";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, RoomKeyRequest.class);
    }

    /**
     * Creates a room key request content.
     *
     * @param action             whether the key is requested or the request cancelled
     * @param body               the requested key, or {@code null}
     * @param requestId          the identifier of the request
     * @param requestingDeviceId the device requesting the key
     * @param otherProperties    the other keys of the content
     * @throws NullPointerException if {@code action}, {@code requestId} or {@code requestingDeviceId} is {@code null}
     */
    public RoomKeyRequest {
        requireNonNull(action);
        requireNonNull(requestId);
        requireNonNull(requestingDeviceId);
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

    /**
     * Information about the requested room key.
     *
     * @param algorithm the encryption algorithm the requested key is used with, for example
     *                      {@code m.megolm.v1.aes-sha2}; never {@code null}
     * @param roomId    the room where the key is used; never {@code null}
     * @param senderKey the Curve25519 key of the device that created the session; {@code null} if absent. Deprecated:
     *                      it should still be sent when the encrypted event has a {@code sender_key}, but must not be
     *                      read nor used to find the session.
     * @param sessionId the ID of the session the key is for; never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroom_key_request m.room_key_request
     */
    public record RequestedKeyInfo(String algorithm, RoomId roomId, String senderKey, String sessionId) {

        /**
         * Creates the information about a requested key.
         *
         * @param algorithm the encryption algorithm of the key
         * @param roomId    the room where the key is used
         * @param senderKey the Curve25519 key of the device that created the session, or {@code null}
         * @param sessionId the ID of the session
         * @throws NullPointerException if {@code algorithm}, {@code roomId} or {@code sessionId} is {@code null}
         */
        public RequestedKeyInfo {
            requireNonNull(algorithm);
            requireNonNull(roomId);
            requireNonNull(sessionId);
        }
    }
}
