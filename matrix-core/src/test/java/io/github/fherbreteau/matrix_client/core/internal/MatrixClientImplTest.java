package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.TransportTester;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.exception.LegacyAuthenticationMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.NotFoundMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.OAuth2AuthenticationMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse.Capabilities;
import io.github.fherbreteau.matrix_client.model.discovery.PolicyServerInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerSupportInformation;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException;
import java.util.List;
import java.util.function.Function;

class MatrixClientImplTest {

    private static final URI BASE = URI.create("https://matrix.example");

    @Test
    void closesOwnedTransport() {
        AtomicInteger closeCount = new AtomicInteger();
        Transport transport = new Transport() {
            @Override
            public void close() {
                closeCount.incrementAndGet();
            }

            @Override
            public Response execute(Request request) {
                if (request.url().getPath().endsWith("/_matrix/client/versions")) {
                    return new Response(200, Map.of(), JsonCodecTester.SUPPORTED_VERSIONS);
                }
                throw new AssertionError("Unexpected request");
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                throw new AssertionError("Unexpected request");
            }
        };
        MatrixClientImpl client = new MatrixClientImpl(BASE, false, new JsonCodecTester(), transport,
                MatrixAuthenticationProvider.withFixedToken("@alice:matrix.example", "token"), true);

        client.close();

        assertThat(closeCount).hasValue(1);
    }

    @Test
    void resolvesDiscoveryFallbacksAndRejectsMissingDependencies() {
        TransportTester transport = new TransportTester();
        JsonCodecTester codec = new JsonCodecTester();
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> new MatrixClientImpl(BASE, false, null, transport, (uri, c, t) -> null))
                .withMessage("Json codec is required");
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> new MatrixClientImpl(BASE, false, codec, null, (uri, c, t) -> null))
                .withMessage("Http transport is required");
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> new MatrixClientImpl(BASE, false, codec, transport, null))
                .withMessage("Authenticator is required");

        URI wellKnownUri = URI.create("https://matrix.example/.well-known/matrix/client");
        transport.registerRequestResponse(new Request(Method.GET, wellKnownUri, Map.of(), null),
                new Response(200, Map.of(), "missing-home-server"));
        codec.registerDeserialization("missing-home-server", new ServerDiscoveryInformation(
                new ServerDiscoveryInformation.HomeServerInfo(URI.create("https://matrix.example")), null, Map.of()));
        MatrixClientImpl noHomeServer = client(true, codec, transport);
        assertThat(noHomeServer.baseUri()).isEqualTo(BASE);

        transport.reset();
        transport.registerRequestResponse(new Request(Method.GET, wellKnownUri, Map.of(), null),
                new Response(200, Map.of(), "missing-base-url"));
        codec.registerDeserialization("missing-base-url",
                new ServerDiscoveryInformation(
                        new ServerDiscoveryInformation.HomeServerInfo(URI.create("https://discovered.example")), null,
                        Map.of()));
        MatrixClientImpl discovered = client(true, codec, transport);
        assertThat(discovered.baseUri()).isEqualTo(URI.create("https://discovered.example"));

        transport.reset();
        transport.registerRequestResponse(new Request(Method.GET, wellKnownUri, Map.of(), null),
                new Response(503, Map.of(), "unavailable"));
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
        codec.registerDeserialization("versions", new VersionsResponse(Map.of(), List.of("v1.10")));
        codec.registerDeserialization("capabilities", new CapabilitiesResponse(
                new Capabilities(null, null, null, null, null, null, null, null, null, Map.of())));
        codec.registerDeserialization("logins", new LoginFlowsResponse(List.of()));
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

        AtomicInteger versionsReads = new AtomicInteger();
        RecordingTransport notFoundTransport = new RecordingTransport(
                request -> request.url().getPath().endsWith("/_matrix/client/versions")
                        && versionsReads.getAndIncrement() == 0 ? responseFor(request, 200, "ok")
                                : responseFor(request, 404, "not-found"));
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
        RecordingTransport transport = new RecordingTransport(request -> request.url().getPath().endsWith("/versions")
                ? new Response(200, Map.of(), JsonCodecTester.SUPPORTED_VERSIONS)
                : request.url().getPath().contains("support") ? new Response(500, Map.of(), "failure")
                        : new Response(404, Map.of(), "not-found"));
        codec.registerDeserialization("not-found", new ErrorBody("M_NOT_FOUND", "Not found", null));
        codec.registerDeserialization("failure", new ErrorBody("M_UNKNOWN", "Failure", null));
        MatrixClient client = client(codec, transport);

        assertThat(client.getServerDiscoveryInformation()).isNull();
        assertThat(client.getPolicyServer()).isNull();
        assertThatExceptionOfType(ResponseMatrixException.class).isThrownBy(client::getServerSupportInformation);
    }

    private static MatrixClientImpl client(JsonCodecTester codec, Transport transport) {
        return new MatrixClientImpl(BASE, false, codec, transport,
                MatrixAuthenticationProvider.withFixedToken("@alice:example.org", "token"));
    }

    private static MatrixClientImpl client(boolean discover, JsonCodecTester codec, Transport transport) {
        return new MatrixClientImpl(BASE, discover, codec, transport,
                MatrixAuthenticationProvider.withFixedToken("@alice:example.org", "token"));
    }

    private static Response responseFor(Request request, int status, String body) {
        if (request.url().getPath().endsWith("/.well-known/matrix/client")) {
            return new Response(status, Map.of(), "ok");
        }
        if (!new Response(status, Map.of(), "").isSuccess()) {
            return new Response(status, Map.of(), body);
        }
        return new Response(status, Map.of(), switch (request.url().getPath()) {
        case "/.well-known/matrix/support" -> "support";
        case "/.well-known/matrix/policy_server" -> "policy";
        case "/_matrix/client/versions" -> "versions";
        case "/_matrix/client/v3/capabilities" -> "capabilities";
        case "/_matrix/client/v3/login" -> "logins";
        case "/_matrix/client/v1/auth_metadata" -> "metadata";
        default -> body;
        });
    }

    private static final class RecordingTransport implements Transport {

        private final Function<Request, Response> responder;

        private RecordingTransport(Function<Request, Response> responder) {
            this.responder = responder;
        }

        @Override
        public Response execute(Request request) {
            return responder.apply(request);
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return CompletableFuture.completedFuture(execute(request));
        }
    }
}
