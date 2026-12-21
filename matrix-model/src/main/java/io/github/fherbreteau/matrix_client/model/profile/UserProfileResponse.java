package io.github.fherbreteau.matrix_client.model.profile;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.net.URI;
import java.util.Map;

/**
 * Complete profile of a user, as returned by the homeserver.
 *
 * @param avatarUrl       the {@code mxc://} URI of the avatar of the user; {@code null} if none is set
 * @param displayname     the display name of the user; {@code null} if none is set
 * @param mTz             the time zone of the user, as an identifier of the IANA Time Zone Database (JSON name
 *                            {@code m.tz}); {@code null} if none is set. The value is not validated: clients must
 *                            expect unknown or invalid values. Added in Matrix v1.16.
 * @param otherProperties the custom profile fields, keyed by their namespaced field name, whose values can be of any
 *                            JSON type; empty or {@code null} when the profile has no custom field. Added in Matrix
 *                            v1.16.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3profileuserid GET
 *       /_matrix/client/v3/profile/{userId}
 * @matrix.changed v1.16 The profile can contain the {@code m.tz} field and custom fields.
 */
public record UserProfileResponse(URI avatarUrl, String displayname, String mTz, Map<String, Object> otherProperties) {
    /** Creates a UserProfileResponse value. */
    public UserProfileResponse {
        otherProperties = ModelValues.immutableValue(otherProperties);
    }

}
