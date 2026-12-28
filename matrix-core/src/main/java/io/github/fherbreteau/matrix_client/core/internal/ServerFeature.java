package io.github.fherbreteau.matrix_client.core.internal;

import java.util.Set;

import io.github.fherbreteau.matrix_client.model.discovery.MatrixVersion;

/**
 * Features added to the specification after the minimum supported version, with the unstable feature flags which mean
 * that a server supports their stable identifiers before advertising that version.
 */
enum ServerFeature {
    AUTHENTICATED_MEDIA(MatrixVersion.of(1, 11), Set.of("org.matrix.msc3916.stable")),
    ANIMATED_THUMBNAILS(MatrixVersion.of(1, 11), Set.of()), ADDITIONAL_CREATORS(MatrixVersion.of(1, 16), Set.of()),
    DEVICE_MASQUERADING(MatrixVersion.of(1, 17), Set.of()),
    CUSTOM_PROFILE_FIELDS(MatrixVersion.of(1, 16), Set.of("uk.tcpip.msc4133.stable")),
    MUTUAL_ROOMS(MatrixVersion.of(1, 19), Set.of("uk.half-shot.msc2666.query_mutual_rooms.stable"));

    private final MatrixVersion introducedIn;
    private final Set<String> stableFlags;

    ServerFeature(MatrixVersion introducedIn, Set<String> stableFlags) {
        this.introducedIn = introducedIn;
        this.stableFlags = stableFlags;
    }

    MatrixVersion introducedIn() {
        return introducedIn;
    }

    Set<String> stableFlags() {
        return stableFlags;
    }
}
