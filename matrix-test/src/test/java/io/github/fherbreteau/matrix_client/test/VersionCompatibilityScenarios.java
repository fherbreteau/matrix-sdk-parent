package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.discovery.MatrixVersion;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

/**
 * Version-aware behaviour checked against every supported Synapse release of the compatibility matrix. What the server
 * supports is read from its own {@code /versions}, never deduced from the release.
 */
abstract class VersionCompatibilityScenarios {

    static MatrixClient client(MatrixServer server) {
        return client(server, server.username(), server.password());
    }

    static MatrixClient client(MatrixServer server, String username, String password) {
        return MatrixClientFactory.factory(server.baseUri()).jsonCodec(new Jackson2JsonCodec())
                .transport(new JdkHttpTransport()).withUsernamePassword(username, password).build();
    }

    @Test
    void exposesTheAdvertisedVersionsBeforeAndAfterLogin(MatrixServer server) throws Exception {
        try (MatrixClient client = client(server)) {
            VersionsResponse anonymous = client.serverVersions();
            assertThat(anonymous.supports(MatrixVersion.MINIMUM_SUPPORTED)).isTrue();

            client.getJoinedRooms();

            assertThat(client.serverVersions()).isEqualTo(client.getVersions());
        }
    }

    @Test
    void downloadsUploadedMedia(MatrixServer server) throws Exception {
        byte[] content = "compatibility".getBytes(StandardCharsets.UTF_8);
        try (MatrixClient client = client(server)) {
            URI mxc = client.mediaManagement().upload(content, "text/plain", "compatibility.txt");

            Response response = client.mediaManagement().download(mxc.getAuthority(), mxc.getPath().substring(1),
                    false);

            assertThat(response.binaryBody()).isEqualTo(content);
        }
    }

    @Test
    void joinsWithCandidateServers(MatrixServer server) throws Exception {
        String serverName = server.username().substring(server.username().indexOf(':') + 1);
        String alias = "compatibility_" + UUID.randomUUID();
        RoomId roomId = createRoom(server, alias);
        // By alias: RoomIdOrAlias does not accept the domainless room IDs of room version 12.
        try (MatrixClient client = client(server)) {
            RoomManagement joined = client.joinRoom(RoomIdOrAlias.of("#" + alias + ":" + serverName), "compatibility",
                    null, List.of(serverName));

            assertThat(joined.roomId()).isEqualTo(roomId);
        }
    }

    // Plain HTTP: the codecs write unset fields of CreateRoomRequest as null, which Synapse rejects.
    private static RoomId createRoom(MatrixServer server, String alias) throws Exception {
        try (HttpClient http = HttpClient.newHttpClient()) {
            String login = "{\"type\":\"m.login.password\",\"identifier\":{\"type\":\"m.id.user\",\"user\":\""
                    + server.username() + "\"},\"password\":\"" + server.password() + "\"}";
            String token = field(post(http, server, "/_matrix/client/v3/login", null, login), "access_token");
            return RoomId.of(field(post(http, server, "/_matrix/client/v3/createRoom", token,
                    "{\"room_alias_name\":\"" + alias + "\"}"), "room_id"));
        }
    }

    private static String post(HttpClient http, MatrixServer server, String path, String token, String body)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(server.baseUri().resolve(path))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return response.body();
    }

    private static String field(String json, String name) {
        Matcher matcher = Pattern.compile("\"" + name + "\":\\s*\"([^\"]+)\"").matcher(json);
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
