package io.github.fherbreteau.matrix_client.model.events.state;

import io.github.fherbreteau.matrix_client.model.events.EventContent;

/**
 * Content of a state event, which updates the state of a room for a given pair of event type and state key.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#types-of-room-events Types of room events
 */
public interface StateEventContent extends EventContent {

}
