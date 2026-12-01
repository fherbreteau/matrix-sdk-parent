package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;

public record KeysClaimBody(Map<UserId, Map<DeviceId, KeyAlgorithm>> oneTimeKeys, Long timeout) {
}
