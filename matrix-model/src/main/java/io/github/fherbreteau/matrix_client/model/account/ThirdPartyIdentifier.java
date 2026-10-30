package io.github.fherbreteau.matrix_client.model.account;

import static java.util.Objects.requireNonNull;

import java.time.Instant;

/**
 * Third-party identifier, such as an email address, that the homeserver associated with the account of the user, as
 * listed in the {@code threepids} of {@code GET /account/3pid}.
 * <p>
 * This is not the list of the identifiers bound to the user in identity servers.
 *
 * @param addedAt     when the homeserver associated the identifier with the user; never {@code null}
 * @param address     the identifier, in the format of its medium; never {@code null}
 * @param medium      the kind of identifier; never {@code null}
 * @param validatedAt when the identifier was validated; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3account3pid GET
 *       /_matrix/client/v3/account/3pid
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3account3pid_response-200_third-party-identifier
 *       Third-party identifier
 */
public record ThirdPartyIdentifier(Instant addedAt, String address, ThirdPartyMedium medium, Instant validatedAt) {

    /**
     * Creates a third-party identifier of the account.
     *
     * @param addedAt     when the identifier was associated with the user
     * @param address     the identifier
     * @param medium      the kind of identifier
     * @param validatedAt when the identifier was validated
     * @throws NullPointerException if any component is {@code null}
     */
    public ThirdPartyIdentifier {
        requireNonNull(addedAt);
        requireNonNull(address);
        requireNonNull(medium);
        requireNonNull(validatedAt);
    }
}
