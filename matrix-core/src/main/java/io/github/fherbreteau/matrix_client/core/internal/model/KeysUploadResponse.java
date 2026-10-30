package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;

/**
 * Response body of the publication of the end-to-end encryption keys of the device.
 *
 * @param oneTimeKeyCounts the number of unclaimed one-time keys held by the server for the device, by algorithm; a
 *                             missing algorithm means zero
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysupload POST
 *       /_matrix/client/v3/keys/upload
 */
public record KeysUploadResponse(Map<KeyAlgorithm, Integer> oneTimeKeyCounts) {
}
