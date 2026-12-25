package io.github.fherbreteau.matrix_client.core.transport;

import java.net.URI;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Redirect policy of the media endpoints, shared by the {@link Transport} implementations.
 *
 * <p>
 * Only {@code GET} requests to a media download or thumbnail endpoint are followed, on status 301, 302, 303, 307 or
 * 308, at most five times and never from {@code https} to {@code http}. Credentials are dropped as soon as the scheme,
 * host or port changes.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaid GET
 *       /_matrix/client/v1/media/download/{serverName}/{mediaId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediathumbnailservernamemediaid GET
 *       /_matrix/client/v1/media/thumbnail/{serverName}/{mediaId}
 */
public final class MediaRedirects {

    private static final int MAX_HOPS = 5;
    private static final String HTTPS = "https";
    private static final Set<Integer> STATUSES = Set.of(301, 302, 303, 307, 308);
    private static final Set<String> CREDENTIALS = Set.of("authorization", "cookie", "proxy-authorization");
    private static final Pattern MEDIA_PATH = Pattern
            .compile("/_matrix/(client/v1/media|media/(r0|v1|v3))/(download|thumbnail)/");

    private MediaRedirects() {
    }

    /**
     * Returns where to resend a request that received a redirect. The media path is checked on the original request
     * only: a followed location may have any path. The caller must not follow a request that has a body.
     *
     * @param method     method of the request that was sent
     * @param url        URI of the request that was sent
     * @param statusCode status of the response
     * @param location   value of the {@code Location} header, or {@code null}
     * @param hop        number of redirects already followed
     * @return the URI to follow, or empty if the response must be returned to the caller
     */
    public static Optional<URI> target(Method method, URI url, int statusCode, String location, int hop) {
        if (hop >= MAX_HOPS || !STATUSES.contains(statusCode) || method != Method.GET || location == null
                || (hop == 0 && !MEDIA_PATH.matcher(url.getRawPath()).find())) {
            return Optional.empty();
        }
        URI target;
        try {
            target = url.resolve(location);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        String scheme = target.getScheme();
        boolean secure = HTTPS.equalsIgnoreCase(scheme);
        if (target.getHost() == null || (!secure && !"http".equalsIgnoreCase(scheme))
                || (!secure && HTTPS.equalsIgnoreCase(url.getScheme()))) {
            return Optional.empty();
        }
        return Optional.of(target);
    }

    /**
     * Indicates whether a request header may be sent to the target of a redirect.
     *
     * @param header name of the header
     * @param from   URI of the request that was redirected
     * @param to     URI returned by {@link #target(Method, URI, int, String, int)}
     * @return {@code false} for {@code Authorization}, {@code Cookie} and {@code Proxy-Authorization} when the origin
     *         changes; otherwise {@code true}
     */
    public static boolean forwards(String header, URI from, URI to) {
        return !CREDENTIALS.contains(header.toLowerCase(Locale.ROOT)) || sameOrigin(from, to);
    }

    private static boolean sameOrigin(URI first, URI second) {
        return first.getScheme().equalsIgnoreCase(second.getScheme())
                && first.getHost().equalsIgnoreCase(Objects.requireNonNull(second.getHost()))
                && port(first) == port(second);
    }

    private static int port(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return HTTPS.equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }
}
