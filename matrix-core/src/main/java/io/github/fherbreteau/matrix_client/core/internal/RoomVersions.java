package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.DEBUG;
import static java.lang.System.Logger.Level.WARNING;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException.Feature;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;

/**
 * Finds room versions and refuses the features that they are known not to support. An unknown or unreadable version
 * never causes a refusal.
 *
 * <p>
 * Thread-safe. A room version never changes, so cached entries are never invalidated; an evicted one is read again.
 * Concurrent misses for a room may each read it.
 */
final class RoomVersions {

    /** Maximum number of rooms whose version is kept, least recently used first out. */
    static final int CACHE_LIMIT = 10_000;

    private static final System.Logger LOGGER = System.getLogger(RoomVersions.class.getName());

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;

    private final Map<RoomId, String> cache;

    RoomVersions(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication) {
        this(baseUri, transport, codec, authentication, newCache());
    }

    /**
     * Creates a reader for one identity over a cache that several of them may share: a room version does not depend on
     * the user.
     */
    RoomVersions(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication,
            Map<RoomId, String> cache) {
        this.cache = cache;
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
    }

    /** Creates a bounded cache of room versions, to be accessed through this class only. */
    static Map<RoomId, String> newCache() {
        return new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<RoomId, String> eldest) {
                return size() > CACHE_LIMIT;
            }
        };
    }

    /** Refuses the feature if the version of the existing room does not support it. */
    void require(RoomId roomId, Feature feature) {
        require(roomId, versionOf(roomId), feature);
    }

    /**
     * Refuses the feature if the given version does not support it.
     *
     * @param roomId  the room, or {@code null} when it does not exist yet
     * @param version the room version, or {@code null} when unknown
     * @param feature the requested feature
     */
    void require(RoomId roomId, String version, Feature feature) {
        if (version == null) {
            LOGGER.log(DEBUG, "Unknown room version, not checking {0} for room {1}", feature, roomId);
            return;
        }
        UnknownValues.roomVersion(version);
        if (feature.isUnsupportedBy(version)) {
            LOGGER.log(WARNING,
                    "Refusing {0} for room {1} of version {2}: it needs one of the room versions {3}, "
                            + "the room must be upgraded",
                    feature, roomId == null ? "being created" : roomId, version, feature.supportedRoomVersions());
            throw new RoomUpgradeRequiredMatrixException(roomId, version, feature);
        }
    }

    /** Keeps the version of a room, when it is known. */
    void remember(RoomId roomId, String version) {
        if (version != null) {
            synchronized (cache) {
                cache.put(roomId, version);
            }
        }
    }

    /**
     * Same as {@link #require(RoomId, Feature)} without blocking the caller; cancelling the future cancels the request
     * reading the room version.
     */
    CompletableFuture<Void> requireAsync(RoomId roomId, Feature feature) {
        String cached = cached(roomId);
        CompletableFuture<String> version = cached != null ? CompletableFuture.completedFuture(cached)
                : Futures.apply(readAsync(() -> versionCall(roomId), "Cannot read the version of room " + roomId),
                        read -> {
                            remember(roomId, read);
                            return read;
                        });
        return Futures.apply(version, known -> {
            require(roomId, known, feature);
            return null;
        });
    }

    /** Returns the default room version of the server, or {@code null} if it cannot be read. */
    String serverDefault() {
        return read(this::serverDefaultCall, "Cannot read the default room version");
    }

    CompletableFuture<String> serverDefaultAsync() {
        return readAsync(this::serverDefaultCall, "Cannot read the default room version");
    }

    private String versionOf(RoomId roomId) {
        String cached = cached(roomId);
        if (cached != null) {
            return cached;
        }
        String version = read(() -> versionCall(roomId), "Cannot read the version of room " + roomId);
        remember(roomId, version);
        return version;
    }

    private String cached(RoomId roomId) {
        synchronized (cache) {
            return cache.get(roomId);
        }
    }

    private String read(Supplier<ApiCall<String>> call, String failureMessage) {
        try {
            return call.get().execute(transport);
        } catch (MatrixException e) {
            LOGGER.log(DEBUG, failureMessage, e);
            return null;
        }
    }

    private CompletableFuture<String> readAsync(Supplier<ApiCall<String>> call, String failureMessage) {
        return Futures.recover(ApiCall.async(transport, call), failure -> {
            if (failure instanceof MatrixException) {
                LOGGER.log(DEBUG, failureMessage, failure);
                return null;
            }
            throw failure instanceof RuntimeException unchecked ? unchecked : new CompletionException(failure);
        });
    }

    private ApiCall<String> serverDefaultCall() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/capabilities").build();
        return ApiCall.get(uri, authentication.buildAuthenticationHeaders(true), this::defaultVersion);
    }

    private String defaultVersion(Response response) {
        if (!response.isSuccess()) {
            return null;
        }
        CapabilitiesResponse body = codec.deserialize(response.body(), CapabilitiesResponse.class);
        if (body == null || body.capabilities() == null || body.capabilities().roomVersions() == null) {
            return null;
        }
        return body.capabilities().roomVersions().defaultVersion();
    }

    private ApiCall<String> versionCall(RoomId roomId) {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/state/m.room.create", roomId)
                .build();
        return ApiCall.get(uri, authentication.buildAuthenticationHeaders(true), this::createdVersion);
    }

    private String createdVersion(Response response) {
        if (!response.isSuccess()) {
            return null;
        }
        Map<?, ?> content = codec.deserialize(response.body(), Map.class);
        if (content == null) {
            return null;
        }
        if (content.get("room_version") instanceof String version) {
            return version;
        }
        // Absent means "1", except after a redaction up to room version 10, which only keeps creator.
        boolean maybeRedacted = content.keySet().stream().allMatch("creator"::equals);
        return content.containsKey("room_version") || maybeRedacted ? null : "1";
    }
}
