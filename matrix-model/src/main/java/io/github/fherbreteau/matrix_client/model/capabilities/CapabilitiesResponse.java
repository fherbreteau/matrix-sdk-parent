package io.github.fherbreteau.matrix_client.model.capabilities;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;
import java.util.Map;

/**
 * Features of the Client-Server API that the homeserver enables for the authenticated user, such as changing the
 * password or the available room versions.
 *
 * @param capabilities the capabilities advertised by the server
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3capabilities GET
 *       /_matrix/client/v3/capabilities
 * @spec https://spec.matrix.org/v1.19/client-server-api/#capabilities-negotiation Capabilities negotiation
 */
public record CapabilitiesResponse(Capabilities capabilities) {

    /**
     * Capabilities advertised by the homeserver. A {@code null} component means that the server did not advertise that
     * capability: the client must then apply the default described by the specification for it.
     *
     * @param _3pidChanges          whether the user can add, remove and change third-party identifiers
     *                                  ({@code m.3pid_changes})
     * @param accountModeration     which moderation actions the user can apply to other accounts through the
     *                                  administration API ({@code m.account_moderation}). Added in Matrix v1.18.
     * @param changePassword        whether the user can change their password ({@code m.change_password})
     * @param forgetForcedUponLeave whether the server automatically forgets the rooms the user leaves
     *                                  ({@code m.forget_forced_upon_leave}). Added in Matrix v1.18.
     * @param getLoginToken         whether the user can generate a single-use login token to sign in on another device
     *                                  ({@code m.get_login_token})
     * @param profileFields         which profile fields the user can change ({@code m.profile_fields}). Added in Matrix
     *                                  v1.16.
     * @param roomVersions          the room versions supported by the server and the default one
     *                                  ({@code m.room_versions})
     * @param setAvatarUrl          whether the user can change their avatar ({@code m.set_avatar_url}). Changed in
     *                                  Matrix v1.16: deprecated in favour of {@code profileFields}.
     * @param setDisplayname        whether the user can change their display name ({@code m.set_displayname}). Changed
     *                                  in Matrix v1.16: deprecated in favour of {@code profileFields}.
     * @param otherProperties       the other capabilities, including custom namespaced ones, keyed by capability name
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3capabilities_response-200_capabilities
     *       Capabilities
     * @matrix.changed v1.18 Added {@code m.account_moderation} and {@code m.forget_forced_upon_leave}.
     */
    public record Capabilities(BooleanCapability _3pidChanges, AccountModerationCapability accountModeration,
            BooleanCapability changePassword, BooleanCapability forgetForcedUponLeave, BooleanCapability getLoginToken,
            ProfileFieldsCapability profileFields, RoomVersionsCapability roomVersions, BooleanCapability setAvatarUrl,
            BooleanCapability setDisplayname, Map<String, Object> otherProperties) {
        /** Creates a Capabilities value. */
        public Capabilities {
            otherProperties = ModelValues.immutableValue(otherProperties);
        }

        /**
         * Capability that is either enabled or disabled.
         *
         * @param enabled whether the feature is available to the user
         * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3capabilities_response-200_booleancapability
         *       BooleanCapability
         */
        public record BooleanCapability(boolean enabled) {
        }

        /**
         * Moderation actions the user can apply to other accounts through the administration API.
         *
         * @param lock    whether the user can lock other accounts
         * @param suspend whether the user can suspend other accounts
         * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3capabilities_response-200_accountmoderationcapability
         *       AccountModerationCapability
         * @matrix.added v1.18
         */
        public record AccountModerationCapability(boolean lock, boolean suspend) {
        }

        /**
         * Profile fields the user is allowed to change.
         *
         * @param allowed    the only fields the user may change; {@code null} when not restricted this way. When set,
         *                       {@code disallowed} has no meaning.
         * @param disallowed the fields the user may not change; {@code null} when not restricted this way
         * @param enabled    whether the user can change profile fields at all
         * @spec https://spec.matrix.org/v1.19/client-server-api/#mprofile_fields-capability m.profile_fields capability
         * @matrix.added v1.16
         */
        public record ProfileFieldsCapability(List<String> allowed, List<String> disallowed, boolean enabled) {
            /** Creates a ProfileFieldsCapability value. */
            public ProfileFieldsCapability {
                allowed = ModelValues.immutableValue(allowed);
                disallowed = ModelValues.immutableValue(disallowed);
            }

        }

        /**
         * Room versions supported by the server.
         *
         * @param available      the supported room versions, mapped to their stability ({@code stable} or
         *                           {@code unstable})
         * @param defaultVersion the room version the server uses when creating a room without an explicit version
         * @spec https://spec.matrix.org/v1.19/client-server-api/#mroom_versions-capability m.room_versions capability
         */
        public record RoomVersionsCapability(Map<String, String> available, String defaultVersion) {
            /** Creates a RoomVersionsCapability value. */
            public RoomVersionsCapability {
                available = ModelValues.immutableValue(available);
            }

        }
    }

}
