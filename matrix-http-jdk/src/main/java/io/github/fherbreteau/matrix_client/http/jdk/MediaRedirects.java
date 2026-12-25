package io.github.fherbreteau.matrix_client.http.jdk;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/** Redirect policy of the Matrix media endpoints. */
final class MediaRedirects {

    private static final int MAX_HOPS = 5;
    private static final String HTTPS = "https";
    private static final Set<Integer> STATUSES = Set.of(301, 302, 303, 307, 308);
    private static final Set<String> CREDENTIALS = Set.of("authorization", "cookie", "proxy-authorization");
    private static final Pattern MEDIA_PATH = Pattern
            .compile("/_matrix/(client/v1/media|media/(r0|v1|v3))/(download|thumbnail)/");

    private MediaRedirects() {
    }

    /**
     * Returns the request to send to follow a response, or empty if the response must be returned to the caller. The
     * media path is checked on the original request only: a followed location may have any path.
     */
    static Optional<HttpRequest> next(HttpResponse<?> response, int hop) {
        HttpRequest request = response.request();
        if (hop >= MAX_HOPS || !STATUSES.contains(response.statusCode()) || !"GET".equals(request.method())
                || (hop == 0 && !MEDIA_PATH.matcher(request.uri().getRawPath()).find())) {
            return Optional.empty();
        }
        return response.headers().firstValue("Location").flatMap(location -> resolve(request.uri(), location))
                .map(target -> redirect(request, target));
    }

    private static Optional<URI> resolve(URI source, String location) {
        URI target;
        try {
            target = source.resolve(location);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        String scheme = target.getScheme();
        boolean secure = HTTPS.equalsIgnoreCase(scheme);
        if (target.getHost() == null || (!secure && !"http".equalsIgnoreCase(scheme))
                || (!secure && HTTPS.equalsIgnoreCase(source.getScheme()))) {
            return Optional.empty();
        }
        return Optional.of(target);
    }

    private static HttpRequest redirect(HttpRequest request, URI target) {
        boolean sameOrigin = sameOrigin(request.uri(), target);
        return HttpRequest
                .newBuilder(request,
                        (name, value) -> sameOrigin || !CREDENTIALS.contains(name.toLowerCase(Locale.ROOT)))
                .uri(target).build();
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
