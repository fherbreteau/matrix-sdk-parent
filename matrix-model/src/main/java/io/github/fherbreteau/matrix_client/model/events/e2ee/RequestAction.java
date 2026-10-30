package io.github.fherbreteau.matrix_client.model.events.e2ee;

/**
 * Action of a key or secret request sent to other devices, in the {@code m.room_key_request} and
 * {@code m.secret.request} events.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroom_key_request m.room_key_request
 * @spec https://spec.matrix.org/v1.19/client-server-api/#msecretrequest m.secret.request
 */
public enum RequestAction {
    /** Requests a key or a secret ({@code request}). */
    REQUEST,
    /** Cancels a previous request with the same request ID ({@code request_cancellation}). */
    REQUEST_CANCELLATION
}
