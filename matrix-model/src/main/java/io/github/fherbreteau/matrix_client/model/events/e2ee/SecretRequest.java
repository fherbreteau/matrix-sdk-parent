package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.secret.request} to-device event, which requests a secret from another device of the user, or
 * cancels such a request. It is sent unencrypted.
 *
 * @param action             whether the secret is requested or the request cancelled; never {@code null}
 * @param name               the name of the requested secret, for example {@value CrossSigningMaster#TYPE}; required
 *                               when {@code action} is {@link RequestAction#REQUEST}, {@code null} if absent
 * @param requestId          the random identifier of the request, unique for the requester and the target; the same ID
 *                               may be used for every device the secret is requested from, and is used to cancel the
 *                               request. Never {@code null}.
 * @param requestingDeviceId the device requesting the secret; never {@code null}
 * @param otherProperties    the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#msecretrequest m.secret.request
 * @spec https://spec.matrix.org/v1.19/client-server-api/#sharing Sharing
 */
public record SecretRequest(RequestAction action, String name, String requestId, DeviceId requestingDeviceId,
        Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.secret.request";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, SecretRequest.class);
    }

    /**
     * Creates a secret request content.
     *
     * @param action             whether the secret is requested or the request cancelled
     * @param name               the name of the requested secret, or {@code null}
     * @param requestId          the identifier of the request
     * @param requestingDeviceId the device requesting the secret
     * @param otherProperties    the other keys of the content
     * @throws NullPointerException if {@code action}, {@code requestId} or {@code requestingDeviceId} is {@code null}
     */
    public SecretRequest {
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
}
