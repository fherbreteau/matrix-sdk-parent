package io.github.fherbreteau.matrix_client.model.e2ee;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * A JSON object signed by one or more users, such as device keys or a cross-signing key.
 * <p>
 * Implementations must be records: the JSON codecs cannot serialize other classes.
 * <p>
 * Properties of a signed object that its model class does not declare are dropped when it is decoded, so writing it
 * again may not produce the bytes that were signed.
 *
 * @spec https://spec.matrix.org/v1.19/appendices/#signing-json Signing JSON
 */
public interface Signed {

    /**
     * Returns the signatures of the object.
     *
     * @return the signatures, mapped from user ID to a map from {@code <algorithm>:<key_identifier>} to the signature
     */
    Map<UserId, Map<KeyId, String>> signatures();
}
