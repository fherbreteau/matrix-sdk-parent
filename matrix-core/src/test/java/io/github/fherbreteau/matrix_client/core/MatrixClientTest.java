package io.github.fherbreteau.matrix_client.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.assertj.core.api.InstanceOfAssertFactories.type;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.internal.MatrixClientImpl;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.discovery.PolicyServerInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerSupportInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerSupportInformation.Contact;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation.HomeServerInfo;

class MatrixClientTest {

    private final JsonCodecTester codec = new JsonCodecTester();

    private final TransportTester transport = new TransportTester();

    @AfterEach
    public void tearDown() {
        codec.reset();
        transport.reset();
    }

    @Test
    void acceptsValidRoomIdsAndAliases() {
        assertThat(RoomIdOrAlias.of("!room:example.org").value()).isEqualTo("!room:example.org");
        assertThat(RoomIdOrAlias.of("#room:example.org").value()).isEqualTo("#room:example.org");
    }

    @Test
    void closesDefaultMatrixClientImplementation() {
        InvocationHandler handler = (proxy, method, arguments) -> {
            if (method.getName().equals("close")) {
                return null;
            }
            if (method.getName().equals("toString")) {
                return "MatrixClientStub";
            }
            if (method.getName().equals("hashCode")) {
                return System.identityHashCode(proxy);
            }
            if (method.getName().equals("equals")) {
                return proxy == arguments[0];
            }
            throw new AssertionError("Unexpected method call: " + method.getName());
        };
        MatrixClient client = (MatrixClient) Proxy.newProxyInstance(MatrixClient.class.getClassLoader(),
                new Class<?>[] { MatrixClient.class }, handler);

        assertThatCode(client::close).doesNotThrowAnyException();
    }

    @Test
    void encodesTheAuthenticationFallbackAddress() {
        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        assertThat(client.authenticationFallbackUri("m.login/terms", "a b&c=d")).hasToString(
                "https://matrix.org/_matrix/client/v3/auth/m.login%2Fterms/fallback/web?session=a%20b%26c%3Dd");
    }

    @Test
    void MatrixClientCreation() {
        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        assertThat(client).isInstanceOf(MatrixClientImpl.class);
    }

    @Test
    void MatrixClientCreationWithDiscovery() {
        // Server Discovery extraction
        codec.registerDeserialization("response", new ServerDiscoveryInformation(
                new HomeServerInfo(URI.create("https://api.mtrix.org")), null, Map.of()));
        URI wellknown = URI.create("https://matrix.org/.well-known/matrix/client");
        transport.registerRequestResponse(new Request(Method.GET, wellknown, Map.of(), null),
                new Response(200, Map.of(), "response"));

        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").discover(true).build();

        assertThat(client).asInstanceOf(type(MatrixClientImpl.class))
                .extracting(MatrixClientImpl::baseUri, type(URI.class)).hasToString("https://api.mtrix.org");
    }

    @Test
    void extractServerDiscoveryInformation() {
        // Server Discovery extraction
        codec.registerDeserialization("response", new ServerDiscoveryInformation(
                new HomeServerInfo(URI.create("https://api.mtrix.org")), null, Map.of()));
        URI wellknown = URI.create("https://matrix.org/.well-known/matrix/client");
        transport.registerRequestResponse(new Request(Method.GET, wellknown, Map.of(), null),
                new Response(200, Map.of(), "response"));

        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        ServerDiscoveryInformation result = client.getServerDiscoveryInformation();
        assertThat(result).extracting(ServerDiscoveryInformation::homeServer).extracting(HomeServerInfo::baseUrl)
                .hasToString("https://api.mtrix.org");
        assertThat(result).extracting(ServerDiscoveryInformation::identityServer).isNull();
        assertThat(result).extracting(ServerDiscoveryInformation::other, map(String.class, Object.class)).isEmpty();
    }

    @Test
    void returnNullWhenServerDiscoveryIsNotDefined() {
        transport.registerRequestResponse(
                new Request(Method.GET, URI.create("https://matrix.org/.well-known/matrix/client"), Map.of(), null),
                new Response(404, Map.of(), "Not found"));
        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        ServerDiscoveryInformation result = client.getServerDiscoveryInformation();
        assertThat(result).isNull();
    }

    @Test
    void returnNullWhenServerDiscoveryRequestIsNotFound() {

        URI wellknown = URI.create("https://matrix.org/.well-known/matrix/client");
        transport.registerRequestResponse(new Request(Method.GET, wellknown, Map.of(), null),
                new Response(404, Map.of(), "Not found"));

        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        ServerDiscoveryInformation result = client.getServerDiscoveryInformation();
        assertThat(result).isNull();
    }

    @Test
    void extractSupportInformation() {
        // Server Discovery extraction
        Contact admin = new Contact(EmailAddress.of("alice@matrix.org"), UserId.of("@alice:matrix.org"),
                "m.role.admin");
        codec.registerDeserialization("response",
                new ServerSupportInformation(List.of(admin), URI.create("https://matrix.org/support.html")));
        URI support = URI.create("https://matrix.org/.well-known/matrix/support");
        transport.registerRequestResponse(new Request(Method.GET, support, Map.of(), null),
                new Response(200, Map.of(), "response"));

        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        ServerSupportInformation result = client.getServerSupportInformation();
        assertThat(result).extracting(ServerSupportInformation::contacts, list(Contact.class)).singleElement()
                .extracting(Contact::emailAddress, Contact::matrixId, Contact::role)
                .containsExactly(EmailAddress.of("alice@matrix.org"), UserId.of("@alice:matrix.org"), "m.role.admin");
        assertThat(result).extracting(ServerSupportInformation::supportPage, type(URI.class))
                .hasToString("https://matrix.org/support.html");
    }

    @Test
    void returnNullWhenSupportInfoIsNotDefined() {
        transport.registerRequestResponse(
                new Request(Method.GET, URI.create("https://matrix.org/.well-known/matrix/support"), Map.of(), null),
                new Response(404, Map.of(), "Not found"));
        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        ServerSupportInformation result = client.getServerSupportInformation();
        assertThat(result).isNull();
    }

    @Test
    void returnNullWhenSupportRequestIsNotFound() {

        URI support = URI.create("https://matrix.org/.well-known/matrix/support");
        transport.registerRequestResponse(new Request(Method.GET, support, Map.of(), null),
                new Response(404, Map.of(), "Not found"));

        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        ServerSupportInformation result = client.getServerSupportInformation();
        assertThat(result).isNull();
    }

    @Test
    void extractPolicyServer() {
        // Server Discovery extraction
        codec.registerDeserialization("response", new PolicyServerInformation(Map.of()));
        URI support = URI.create("https://matrix.org/.well-known/matrix/policy_server");
        transport.registerRequestResponse(new Request(Method.GET, support, Map.of(), null),
                new Response(200, Map.of(), "response"));

        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        PolicyServerInformation result = client.getPolicyServer();
        assertThat(result).extracting(PolicyServerInformation::publicKeys, map(String.class, String.class)).isEmpty();
    }

    @Test
    void returnNullWhenPolicyServerIsNotDefined() {
        transport.registerRequestResponse(new Request(Method.GET,
                URI.create("https://matrix.org/.well-known/matrix/policy_server"), Map.of(), null),
                new Response(404, Map.of(), "Not found"));
        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        PolicyServerInformation result = client.getPolicyServer();
        assertThat(result).isNull();
    }

    @Test
    void returnNullWhenPolicyServerRequestIsNotFound() {
        URI support = URI.create("https://matrix.org/.well-known/matrix/policy_server");
        transport.registerRequestResponse(new Request(Method.GET, support, Map.of(), null),
                new Response(404, Map.of(), "Not found"));

        MatrixClient client = MatrixClientFactory.factory("https://matrix.org").jsonCodex(codec).transport(transport)
                .withUsernamePassword("alice", "password").build();

        PolicyServerInformation result = client.getPolicyServer();
        assertThat(result).isNull();
    }

    @Test
    void shouldExtractApiVersionsWhenUnauthenticated() {
        URI versions = URI.create("https://chat.example.org/_matrix/client/versions");
        transport.registerRequestResponse(new Request(Method.GET, versions, Map.of(), null),
                new Response(200, Map.of(), "versions"));
        codec.registerDeserialization("versions",
                new VersionsResponse(Map.of("org.example.my_feature", true), List.of("r0.0.1", "v1.10")));

        MatrixClient client = MatrixClientFactory.factory("https://chat.example.org").jsonCodex(codec)
                .transport(transport).withUsernamePassword("alice", "password").build();

        VersionsResponse result = client.getVersions();
        assertThat(result).extracting(VersionsResponse::versions, list(String.class)).hasSize(2)
                .containsExactly("r0.0.1", "v1.10");
        assertThat(result).extracting(VersionsResponse::unstableFeatures, map(String.class, Object.class)).hasSize(1)
                .extractingByKey("org.example.my_feature").isEqualTo(Boolean.TRUE);
    }
}
