package io.github.fherbreteau.matrix_client.model.discovery;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Versions of the specification and unstable features supported by the homeserver.
 * <p>
 * Since v1.10, the answer may differ when the request is authenticated: servers may enable some unstable features only
 * for some users.
 *
 * @param unstableFeatures experimental features advertised by the server, keyed by their namespaced name, with
 *                             {@code true} when enabled; clients should not rely on them in stable releases
 * @param versions         every version of the specification the server supports, of the form {@code vX.Y}, or
 *                             {@code rX.Y.Z} for historical versions
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
 */
public record VersionsResponse(Map<String, Boolean> unstableFeatures, List<String> versions) {

    /**
     * Creates the versions supported by a homeserver.
     *
     * @param unstableFeatures the experimental features advertised by the server, or {@code null}
     * @param versions         the versions of the specification the server supports
     * @throws NullPointerException if {@code versions} is {@code null}
     */
    public VersionsResponse {
        unstableFeatures = ModelValues.immutableValue(unstableFeatures);
        versions = ModelValues.immutableValue(versions);

        requireNonNull(versions);
    }

    /**
     * Tells whether the server advertises the given version or a later one.
     *
     * @param version version to look for
     * @return {@code true} if an advertised version is at least {@code version}; unrecognized entries are ignored
     * @throws NullPointerException if {@code version} is {@code null}
     */
    public boolean supports(MatrixVersion version) {
        requireNonNull(version);
        return versions.stream().map(MatrixVersion::parse).flatMap(Optional::stream)
                .anyMatch(advertised -> advertised.compareTo(version) >= 0);
    }
}