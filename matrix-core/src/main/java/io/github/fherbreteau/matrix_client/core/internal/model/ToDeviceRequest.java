package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;

public record ToDeviceRequest(Map<UserId, Map<DeviceId, EventContent>> messages) {
}
