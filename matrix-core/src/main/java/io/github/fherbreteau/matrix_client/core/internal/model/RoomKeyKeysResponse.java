package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.RoomKeyBackup;

/**
 * RoomKeyKeysResponse
 */
public record RoomKeyKeysResponse(Map<RoomId, RoomKeyBackup> rooms) {

}
