package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.WARNING;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.UnsupportedServerMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.discovery.MatrixVersion;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

/**
 * Versions advertised by the homeserver to one client, read after discovery and again after each login, or on first
 * need for a virtual user of an application service.
 */
final class ServerCompatibility {

    private static final System.Logger LOGGER = System.getLogger(ServerCompatibility.class.getName());

    private final URI versionsUri;
    private final JsonCodec codec;
    private final Transport transport;
    private final AtomicReference<VersionsResponse> versions = new AtomicReference<>();
    private final Supplier<VersionsResponse> current;

    private ServerCompatibility() {
        this.versionsUri = null;
        this.codec = null;
        this.transport = null;
        this.current = versions::get;
    }

    ServerCompatibility(URI baseUri, JsonCodec codec, Transport transport) {
        this.versionsUri = UriBuilder.fromBase(baseUri).path("_matrix/client/versions").build();
        this.codec = codec;
        this.transport = transport;
        this.current = versions::get;
    }

    /** Returns a separate view of the same server, starting from the versions known by this one. */
    ServerCompatibility copy() {
        return new ServerCompatibility(versionsUri, codec, transport, versions.get());
    }

    private ServerCompatibility(URI versionsUri, JsonCodec codec, Transport transport, VersionsResponse known) {
        this.versionsUri = versionsUri;
        this.codec = codec;
        this.transport = transport;
        this.current = versions::get;
        versions.set(known);
    }

    private ServerCompatibility(Supplier<VersionsResponse> current) {
        this.versionsUri = null;
        this.codec = null;
        this.transport = null;
        this.current = current;
    }

    /**
     * Returns a read-only view which asks the supplier for the versions each time it needs them. Neither
     * {@link #discover()} nor {@link #refresh(String)} applies to it.
     */
    static ServerCompatibility supplied(Supplier<VersionsResponse> current) {
        return new ServerCompatibility(current);
    }

    /**
     * Compatibility of a management object built without a client: the versions are unknown, so nothing is adapted.
     */
    static ServerCompatibility unknown() {
        return new ServerCompatibility();
    }

    /**
     * Tells whether the server advertises the version which introduced the feature, or a flag meaning that it supports
     * it ahead of that version. Unknown versions count as supporting it.
     */
    boolean supports(ServerFeature feature) {
        VersionsResponse advertised = current.get();
        return advertised == null || advertised.supports(feature.introducedIn()) || isPreStable(advertised, feature);
    }

    /**
     * Logs that an endpoint about to be called is pre-stable on the server.
     */
    void checkEndpoint(ServerFeature feature) {
        VersionsResponse advertised = current.get();
        if (advertised != null && !advertised.supports(feature.introducedIn()) && isPreStable(advertised, feature)) {
            LOGGER.log(WARNING, "{0} is pre-stable on this server: it does not advertise {1}", feature,
                    feature.introducedIn());
        }
    }

    /**
     * Logs that a parameter about to be sent is pre-stable on the server, or may be ignored by it without error.
     */
    void checkParameter(ServerFeature feature, String parameter) {
        VersionsResponse advertised = current.get();
        if (advertised == null || advertised.supports(feature.introducedIn())) {
            return;
        }
        if (isPreStable(advertised, feature)) {
            checkEndpoint(feature);
        } else {
            LOGGER.log(WARNING, "The server does not advertise {0} and may ignore the parameter {1} without error",
                    feature.introducedIn(), parameter);
        }
    }

    private static boolean isPreStable(VersionsResponse advertised, ServerFeature feature) {
        Map<String, Boolean> flags = advertised.unstableFeatures();
        return flags != null && feature.stableFlags().stream().anyMatch(flag -> Boolean.TRUE.equals(flags.get(flag)));
    }

    /**
     * Reads the versions without authentication and checks the minimum supported version.
     */
    void discover() {
        VersionsResponse response = read(Map.of());
        if (!response.supports(MatrixVersion.MINIMUM_SUPPORTED)) {
            throw new UnsupportedServerMatrixException(String.join(", ", response.versions()));
        }
        versions.set(response);
    }

    /**
     * Reads the versions again for a new session. A failure keeps the known versions, so that it does not fail a login
     * which succeeded.
     */
    void refresh(String accessToken) {
        try {
            versions.set(read(Map.of("Authorization", "Bearer " + accessToken)));
        } catch (RuntimeException failure) {
            LOGGER.log(WARNING, "Could not read the server versions after login, keeping the previous ones", failure);
        }
    }

    VersionsResponse versions() {
        return current.get();
    }

    /** Reads the versions with the given headers, without keeping them. */
    VersionsResponse read(Map<String, String> headers) {
        Response response = transport.get(versionsUri, headers);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), VersionsResponse.class);
        }
        throw new ErrorHandler(codec).handleException(response);
    }
}
