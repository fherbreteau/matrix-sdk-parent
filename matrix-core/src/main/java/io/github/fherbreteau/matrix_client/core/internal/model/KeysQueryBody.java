package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;

public record KeysQueryBody(Map<UserId, List<DeviceId>> deviceKeys, Long timeout) {
}
