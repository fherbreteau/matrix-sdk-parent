package io.github.fherbreteau.matrix_client.core;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.ServiceLoader;

import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.MatrixClientImpl;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;

/**
 *
 * @author FrancoisHERBRETEAU
 */
public class MatrixClientFactory {

    private final URI baseUrl;
    private boolean discover;
    private JsonCodec jsonCodec;
    private HttpTransport transport;
    private MatrixAuthenticationProvider authenticator;

    private MatrixClientFactory(URI baseUrl) {
        this.baseUrl = Objects.requireNonNull(baseUrl);
    }

    public MatrixClientFactory jsonCodex(JsonCodec codec) {
        jsonCodec = codec;
        return this;
    }

    public MatrixClientFactory transport(HttpTransport transport) {
        this.transport = transport;
        return this;
    }

    public MatrixClientFactory discover(boolean discover) {
        this.discover = discover;
        return this;
    }

    public MatrixClientFactory authenticator(MatrixAuthenticationProvider authenticator) {
        this.authenticator = authenticator;
        return this;
    }

    public MatrixClientFactory withUsernamePassword(String username, String password) {
        return withUsernamePassword(username, password, false);
    }

    public MatrixClientFactory withUsernamePassword(String username, String password, boolean refresh) {
        return authenticator(MatrixAuthenticationProvider.withUsernamePassword(username, password, refresh));
    }

    public MatrixClientFactory withAccessToken(String accessToken) {
        return authenticator(MatrixAuthenticationProvider.withFixedToken(accessToken));
    }

    public MatrixClient build() {
        if (jsonCodec == null) {
            jsonCodec = loadCodecFromServices();
        }
        if (transport == null) {
            transport = loadTransportFromServices();
        }
        if (authenticator == null) {
            throw new IllegalStateException("MatrixAuthenticatorProvider is required");
        }
        return new MatrixClientImpl(baseUrl, discover, jsonCodec, transport, authenticator);
    }

    private JsonCodec loadCodecFromServices() {
        ServiceLoader<JsonCodec> loader = ServiceLoader.load(JsonCodec.class);
        List<JsonCodec> codecs = loader.stream().map(p -> p.get()).toList();
        if (codecs.isEmpty()) {
            throw new IllegalStateException(
                    "No Json Codec found! At least one json codec must be available in classpath");
        }
        if (codecs.size() > 1) {
            throw new IllegalStateException(
                    "Too many Json Codec found! use jsonCodec(JsonCodec codec) to specify implementation to use");
        }
        return codecs.getFirst();
    }

    private HttpTransport loadTransportFromServices() {
        ServiceLoader<HttpTransport> loader = ServiceLoader.load(HttpTransport.class);
        List<HttpTransport> executors = loader.stream().map(p -> p.get()).toList();
        if (executors.isEmpty()) {
            throw new IllegalStateException(
                    "No Http Transport found! At least one http transport must be available in classpath");
        }
        if (executors.size() > 1) {
            throw new IllegalStateException(
                    "Too many Http Transport found! use transport(HttpTransport transport) to specify implementation to use");
        }
        return executors.getFirst();
    }

    public static MatrixClientFactory factory(URI baseUri) {
        if (baseUri == null) {
            throw new IllegalArgumentException("baseUrl is required");
        }
        if (!List.of("http", "https").contains(baseUri.getScheme())) {
            throw new IllegalArgumentException("Unsupported Scheme. Only http or https are supported");
        }
        return new MatrixClientFactory(baseUri);
    }

    public static MatrixClientFactory factory(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("baseUrl is required");
        }
        URI uri = URI.create(baseUrl);

        return MatrixClientFactory.factory(uri);
    }
}
