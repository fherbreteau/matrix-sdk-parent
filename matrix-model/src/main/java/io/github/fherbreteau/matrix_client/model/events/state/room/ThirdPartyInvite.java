package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.third_party_invite} state event, which acts as an {@code m.room.member} invite for a
 * third-party identifier that has no user ID yet. The state key is the token of the invite, which the identity server
 * signs; anyone presenting a signature of that token by one of the public keys may use the invite to join the room.
 *
 * @param displayName     a user-readable name for the invited user ({@code display_name}), which should not contain
 *                            their third-party identifier, so that accepting the invite does not leak the association
 *                            between the user ID and the third-party identifier; never {@code null}
 * @param keyValidityUrl  the URL to fetch, with the query string {@code public_key=<public_key>}, to check whether
 *                            {@code public_key} has been revoked ({@code key_validity_url}); it returns a JSON object
 *                            with a boolean {@code valid} property. Never {@code null}.
 * @param publicKey       an Ed25519 public key with which the token must be signed, encoded in unpadded Base64 with the
 *                            standard or URL-safe alphabet ({@code public_key}); kept for backwards compatibility, a
 *                            signature by any key of {@code public_keys} is also sufficient. Never {@code null}.
 * @param publicKeys      the keys with which the token may be signed ({@code public_keys}); {@code null} when absent
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomthird_party_invite m.room.third_party_invite
 */
public record ThirdPartyInvite(String displayName, URI keyValidityUrl, String publicKey, List<PublicKey> publicKeys,
        Map<String, Object> otherProperties) implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.third_party_invite";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, ThirdPartyInvite.class);
    }

    /**
     * Creates the content of a third-party invite event.
     *
     * @param displayName     a user-readable name for the invited user
     * @param keyValidityUrl  the URL that checks whether {@code publicKey} was revoked
     * @param publicKey       an Ed25519 public key with which the token must be signed
     * @param publicKeys      the keys with which the token may be signed, or {@code null}
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code displayName}, {@code keyValidityUrl} or {@code publicKey} is {@code null}
     */
    public ThirdPartyInvite {
        requireNonNull(displayName);
        requireNonNull(keyValidityUrl);
        requireNonNull(publicKey);
        publicKeys = ModelValues.immutableValue(publicKeys);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Returns the event type of this content.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }

    /**
     * Public key with which the token of a third-party invite may be signed.
     *
     * @param keyValidityUrl the URL to fetch, with the query string {@code public_key=<public_key>}, to check whether
     *                           the key has been revoked ({@code key_validity_url}); it returns a JSON object with a
     *                           boolean {@code valid} property. {@code null} when absent, in which case the key is
     *                           valid indefinitely.
     * @param publicKey      an Ed25519 public key, encoded in unpadded Base64 with the standard or URL-safe alphabet
     *                           ({@code public_key}); never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomthird_party_invite m.room.third_party_invite
     */
    public record PublicKey(URI keyValidityUrl, String publicKey) {

        /**
         * Creates a public key of a third-party invite.
         *
         * @param keyValidityUrl the URL that checks whether the key was revoked, or {@code null}
         * @param publicKey      the Ed25519 public key
         * @throws NullPointerException if {@code publicKey} is {@code null}
         */
        public PublicKey {
            requireNonNull(publicKey);
        }
    }
}
