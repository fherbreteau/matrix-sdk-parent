package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.e2ee.SignatureUploadFailure;

/**
 * Response body of the publication of signatures of keys.
 *
 * @param failures the signatures that failed, mapped from user ID to a map from key ID to the error; {@code null} or
 *                     empty when every signature was stored
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keyssignaturesupload POST
 *       /_matrix/client/v3/keys/signatures/upload
 */
public record SignaturesUploadResponse(Map<UserId, Map<String, SignatureUploadFailure>> failures) {
}
