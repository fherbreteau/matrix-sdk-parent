package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.WARNING;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

/**
 * Versions of the virtual users of an application service, read on first need with identity assertion, without logging
 * the user in. When they cannot be read, those of the application service are used and the next need reads them again.
 *
 * <p>
 * Thread-safe. Concurrent needs of one user share one request. The least recently used users are evicted first, and
 * read again when needed. No lock is held during a request.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
 * @spec https://spec.matrix.org/v1.19/application-service-api/#identity-assertion Identity assertion
 */
final class VirtualUserVersions {

    /** Maximum number of users whose versions are kept. */
    static final int CACHE_LIMIT = 10_000;

    private static final System.Logger LOGGER = System.getLogger(VirtualUserVersions.class.getName());

    private final MatrixContext context;
    private final Map<String, String> headers;
    private final Map<UserId, CompletableFuture<VersionsResponse>> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UserId, CompletableFuture<VersionsResponse>> eldest) {
            return size() > CACHE_LIMIT;
        }
    };

    VirtualUserVersions(MatrixContext context, String asToken) {
        this.context = context;
        this.headers = Map.of("Authorization", "Bearer " + asToken);
    }

    /** Returns the versions of the user, reading them if they are not known. */
    VersionsResponse of(UserId userId) {
        CompletableFuture<VersionsResponse> pending = new CompletableFuture<>();
        CompletableFuture<VersionsResponse> known;
        synchronized (cache) {
            known = cache.putIfAbsent(userId, pending);
        }
        if (known != null) {
            return known.join();
        }
        VersionsResponse versions = context.compatibility().versions();
        boolean read = false;
        try {
            versions = read(userId);
            read = true;
        } catch (RuntimeException failure) {
            LOGGER.log(WARNING,
                    "Could not read the server versions of " + userId + ", using those of the application service",
                    failure);
        } finally {
            if (!read) {
                synchronized (cache) {
                    cache.remove(userId, pending);
                }
            }
            // Always completed, so that no waiting thread is left blocked.
            pending.complete(versions);
        }
        return versions;
    }

    private VersionsResponse read(UserId userId) {
        URI baseUri = context.baseUri();
        return new ServerCompatibility(baseUri, context.codec(),
                IdentityTransport.wrap(context.transport(), RequestIdentity.virtualUser(userId, null))).read(headers);
    }
}
