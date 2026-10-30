package io.github.fherbreteau.matrix_client.model.e2ee;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;

/**
 * Request body of the publication of the cross-signing keys of the current user.
 * <p>
 * The endpoint uses the User-Interactive Authentication API for regular clients, except when no master key is stored
 * yet or when the request contains exactly the keys already stored. Application services do not need it.
 *
 * @param masterKey      the master key of the user; {@code null} when absent
 * @param selfSigningKey the self-signing key of the user, signed by the accompanying master key or by the most recently
 *                           uploaded one; {@code null} when absent
 * @param userSigningKey the user-signing key of the user, signed by the accompanying master key or by the most recently
 *                           uploaded one; {@code null} when absent
 * @param auth           the additional authentication data of the User-Interactive Authentication API; {@code null} for
 *                           the first attempt or when no authentication is required. Changed in Matrix v1.11: not
 *                           required when no master key exists or the keys are unchanged. Changed in Matrix v1.17: not
 *                           required when the request is made by an application service.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysdevice_signingupload POST
 *       /_matrix/client/v3/keys/device_signing/upload
 * @spec https://spec.matrix.org/v1.19/client-server-api/#user-interactive-authentication-api User-Interactive
 *       Authentication API
 * @matrix.changed v1.11 User-Interactive Authentication is not required when no master key is stored or when the
 *                 uploaded keys match the stored ones.
 * @matrix.changed v1.17 User-Interactive Authentication is no longer required when the endpoint is used by an
 *                 application service.
 */
public record CrossSigningKeysUploadRequest(CrossSigningKey masterKey, CrossSigningKey selfSigningKey,
        CrossSigningKey userSigningKey, AuthenticationData auth) {
}
