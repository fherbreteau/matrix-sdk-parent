package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.TransportTester;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.exception.LegacyAuthenticationMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.NotFoundMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.OAuth2AuthenticationMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.HttpMethod;
import io.github.fherbreteau.matrix_client.core.transport.HttpRequest;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse.Capabilities;
import io.github.fherbreteau.matrix_client.model.discovery.PolicyServerInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerSupportInformation;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

class MatrixClientImplTest {

    private static final URI BASE = URI.create("https://matrix.example");

    @Test
    void resolvesDiscoveryFallbacksAndRejectsMissingDependencies() {
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(
                () -> new MatrixClientImpl(BASE, false, null, new TransportTester(), (uri, codec, transport) -> null))
                .withMessage("Json codec is required");
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(
                () -> new MatrixClientImpl(BASE, false, new JsonCodecTester(), null, (uri, codec, transport) -> null))
                .withMessage("Http transport is required");
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> new MatrixClientImpl(BASE, false, new JsonCodecTester(), new TransportTester(), null))
                .withMessage("Authenticator is required");

        JsonCodecTester codec = new JsonCodecTester();
        TransportTester transport = new TransportTester();
        URI wellKnownUri = URI.create("https://matrix.example/.well-known/matrix/client");
        transport.registerRequestResponse(new HttpRequest(HttpMethod.GET, wellKnownUri, Map.of(), null),
                new HttpResponse(200, Map.of(), "missing-home-server"));
        codec.registerDeserialization("missing-home-server", new ServerDiscoveryInformation(
                new ServerDiscoveryInformation.HomeServerInfo(URI.create("https://matrix.example")), null, Map.of()));
        MatrixClientImpl noHomeServer = client(true, codec, transport);
        assertThat(noHomeServer.baseUri()).isEqualTo(BASE);

        transport.reset();
        transport.registerRequestResponse(new HttpRequest(HttpMethod.GET, wellKnownUri, Map.of(), null),
                new HttpResponse(200, Map.of(), "missing-base-url"));
        codec.registerDeserialization("missing-base-url",
                new ServerDiscoveryInformation(
                        new ServerDiscoveryInformation.HomeServerInfo(URI.create("https://discovered.example")), null,
                        Map.of()));
        MatrixClientImpl discovered = client(true, codec, transport);
        assertThat(discovered.baseUri()).isEqualTo(URI.create("https://discovered.example"));

        transport.reset();
        transport.registerRequestResponse(new HttpRequest(HttpMethod.GET, wellKnownUri, Map.of(), null),
                new HttpResponse(503, Map.of(), "unavailable"));
        assertThat(client(true, codec, transport).baseUri()).isEqualTo(BASE);
        assertThat(client(false, codec, transport).baseUri()).isEqualTo(BASE);
    }

    @Test
    void servesSuccessfulInformationAndMapsEndpointErrors() {
        JsonCodecTester codec = new JsonCodecTester();
        RecordingTransport transport = new RecordingTransport(request -> responseFor(request, 200, "ok"));
        codec.registerDeserialization("ok", new ServerDiscoveryInformation(
                new ServerDiscoveryInformation.HomeServerInfo(URI.create("https://matrix.example")), null, Map.of()));
        codec.registerDeserialization("support", new ServerSupportInformation(null, null));
        codec.registerDeserialization("policy", new PolicyServerInformation(Map.of()));
        codec.registerDeserialization("versions", new VersionsResponse(Map.of(), java.util.List.of()));
        codec.registerDeserialization("capabilities", new CapabilitiesResponse(
                new Capabilities(null, null, null, null, null, null, null, null, null, Map.of())));
        codec.registerDeserialization("logins", new LoginFlowsResponse(java.util.List.of()));
        codec.registerDeserialization("metadata",
                new AuthMetadataResponse(null, null, null, null, null, null, null, null, null, null, null, null, null));
        MatrixClient client = client(codec, transport);

        assertThat(client.getServerDiscoveryInformation()).isNotNull();
        assertThat(client.getServerSupportInformation()).isNotNull();
        assertThat(client.getPolicyServer()).isNotNull();
        assertThat(client.getVersions()).isNotNull();
        assertThat(client.getCapabilities()).isNotNull();
        assertThat(client.getLegacyLogins()).isNotNull();
        assertThat(client.getAuthMetadata()).isNotNull();

        RecordingTransport notFoundTransport = new RecordingTransport(
                request -> responseFor(request, 404, "not-found"));
        codec.registerDeserialization("not-found", new ErrorBody("M_NOT_FOUND", "Not found", null));
        MatrixClient notFoundClient = client(codec, notFoundTransport);
        assertThatExceptionOfType(LegacyAuthenticationMatrixException.class)
                .isThrownBy(notFoundClient::getLegacyLogins);
        assertThatExceptionOfType(OAuth2AuthenticationMatrixException.class)
                .isThrownBy(notFoundClient::getAuthMetadata);
        assertThatExceptionOfType(NotFoundMatrixException.class).isThrownBy(notFoundClient::getVersions);
    }

    @Test
    void doesNotExposeOptionalManagementDependenciesAsNull() {
        MatrixClient client = client(new JsonCodecTester(), new TransportTester());

        assertThat(client.eventMapper()).isNotNull();
        assertThat(client.userManagement()).isNotNull();
        assertThat(client.userDirectoryManagement()).isNotNull();
        assertThat(client.accountManagement()).isNotNull();
        assertThat(client.deviceManagement()).isNotNull();
        assertThat(client.encryptionManagement()).isNotNull();
        assertThat(client.messageSearchManagement()).isNotNull();
        assertThat(client.spaceManagement()).isNotNull();
        assertThat(client.profileManagement()).isNotNull();
        assertThat(client.presenceManagement()).isNotNull();
        assertThat(client.pushManagement()).isNotNull();
        assertThat(client.thirdPartyManagement()).isNotNull();
        assertThat(client.serverAdminManagement()).isNotNull();
        assertThat(client.voipManagement()).isNotNull();
        assertThat(client.mediaManagement()).isNotNull();
        assertThat(client.syncClient()).isNotNull();
        assertThat(client.userDataManagement()).isNotNull();
    }

    @Test
    void returnsNullForOptionalWellKnownNotFoundAndThrowsForOtherFailures() {
        JsonCodecTester codec = new JsonCodecTester();
        RecordingTransport transport = new RecordingTransport(
                request -> request.url().getPath().contains("support") ? new HttpResponse(500, Map.of(), "failure")
                        : new HttpResponse(404, Map.of(), "not-found"));
        codec.registerDeserialization("not-found", new ErrorBody("M_NOT_FOUND", "Not found", null));
        codec.registerDeserialization("failure", new ErrorBody("M_UNKNOWN", "Failure", null));
        MatrixClient client = client(codec, transport);

        assertThat(client.getServerDiscoveryInformation()).isNull();
        assertThat(client.getPolicyServer()).isNull();
        assertThatExceptionOfType(io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException.class)
                .isThrownBy(client::getServerSupportInformation);
    }

    private static MatrixClientImpl client(JsonCodecTester codec, HttpTransport transport) {
        return new MatrixClientImpl(BASE, false, codec, transport,
                MatrixAuthenticationProvider.withFixedToken("@alice:example.org", "token"));
    }

    private static MatrixClientImpl client(boolean discover, JsonCodecTester codec, HttpTransport transport) {
        return new MatrixClientImpl(BASE, discover, codec, transport,
                MatrixAuthenticationProvider.withFixedToken("@alice:example.org", "token"));
    }

    private static HttpResponse responseFor(HttpRequest request, int status, String body) {
        if (request.url().getPath().endsWith("/.well-known/matrix/client")) {
            return new HttpResponse(status, Map.of(), "ok");
        }
        if (!new HttpResponse(status, Map.of(), "").isSuccess()) {
            return new HttpResponse(status, Map.of(), body);
        }
        return new HttpResponse(status, Map.of(), switch (request.url().getPath()) {
        case "/.well-known/matrix/support" -> "support";
        case "/.well-known/matrix/policy_server" -> "policy";
        case "/_matrix/client/versions" -> "versions";
        case "/_matrix/client/v3/capabilities" -> "capabilities";
        case "/_matrix/client/v3/login" -> "logins";
        case "/_matrix/client/v1/auth_metadata" -> "metadata";
        default -> body;
        });
    }

    private static final class RecordingTransport implements HttpTransport {

        private final java.util.function.Function<HttpRequest, HttpResponse> responder;

        private RecordingTransport(java.util.function.Function<HttpRequest, HttpResponse> responder) {
            this.responder = responder;
        }

        @Override
        public HttpResponse execute(HttpRequest request) {
            return responder.apply(request);
        }

        @Override
        public CompletableFuture<HttpResponse> executeAsync(HttpRequest request) {
            return CompletableFuture.completedFuture(execute(request));
        }
    }
}
