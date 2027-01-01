package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.UserDataManagement;
import io.github.fherbreteau.matrix_client.core.appservice.ApplicationService;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterResponse;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.HomeserverExtension;

/**
 * Application service mode against Synapse. The raw requests record what the server does with the requests which the
 * SDK refuses to send.
 */
@EnableMatrix(image = "matrixdotorg/synapse:v1.164.1", testUserAdmin = true, applicationServices = @EnableMatrix.ApplicationService(id = "irc", asToken = "as-token", hsToken = "hs-token", senderLocalpart = "_irc_bot", users = @EnableMatrix.Namespace(regex = "@_irc_.*:localhost", exclusive = true), rateLimited = false))
@ExtendWith(HomeserverExtension.class)
class ApplicationServiceSynapseIntegrationTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final String AS_TOKEN = "as-token";

    private Homeserver homeserver;

    @BeforeEach
    void recordRequests(Homeserver fixtures) {
        homeserver = fixtures;
    }

    @Test
    void actsAsItselfAndAsAVirtualUser(MatrixServer server) {
        try (ApplicationService appService = applicationService(server)) {
            UserId user = appService.registerUser(localpart());
            MatrixClient client = appService.client(user);

            assertThat(appService.senderClient().userDataManagement().whoAmI().userId().value())
                    .isEqualTo("@_irc_bot:localhost");
            assertThat(client.userDataManagement().whoAmI().userId()).isEqualTo(user);
            assertThat(client.syncClient().syncImmediate(null, null, null, null, null).nextBatch()).isNotBlank();
        }
    }

    @Test
    void logsAUserIn(MatrixServer server) {
        try (ApplicationService appService = applicationService(server)) {
            UserId user = appService.registerUser(localpart());
            MatrixClient client = appService.login(user, DeviceId.of("BRIDGE"), "Bridge");

            assertThat(client.userDataManagement().whoAmI().userId()).isEqualTo(user);
            assertThat(client.userDataManagement().whoAmI().deviceId()).isEqualTo(DeviceId.of("BRIDGE"));
            assertThat(client.syncClient().syncImmediate(null, null, null, null, null).nextBatch()).isNotBlank();
            client.logout();
            // The application service is unaffected by the session it opened.
            assertThat(appService.client(user).userDataManagement().whoAmI().userId()).isEqualTo(user);
        }
    }

    @Test
    void registersAUserThroughTheClientApi(MatrixServer server) {
        try (ApplicationService appService = applicationService(server)) {
            String localpart = localpart();
            RegisterRequest request = new RegisterRequest(null, null, true, null, null, null,
                    "m.login.application_service", localpart);

            RegisterResponse response = appService.senderClient().userManagement().registerUser(request);

            assertThat(response.userId().value()).isEqualTo("@" + localpart + ":localhost");
        }
    }

    @Test
    void sendsAMessageWithItsOwnTimestampAndPublishesTheRoom(MatrixServer server) throws Exception {
        try (ApplicationService appService = applicationService(server)) {
            UserId user = appService.registerUser(localpart());
            RoomId roomId = RoomId.of(
                    field(send(server, "POST", "/_matrix/client/v3/createRoom" + asUser(user), AS_TOKEN, "{}").body(),
                            "room_id"));
            RoomManagement room = appService.client(user).getRoomById(roomId);

            EventId eventId = room.sendMessage(UUID.randomUUID().toString(),
                    new TextMessage("hello", null, null, null, null, null, null), Instant.ofEpochMilli(1_000_000));

            HttpResponse<String> event = send(server, "GET", "/_matrix/client/v3/rooms/" + encode(roomId.value())
                    + "/event/" + encode(eventId.value()) + asUser(user), AS_TOKEN, null);
            assertThat(event.body()).contains("\"origin_server_ts\":1000000", "\"sender\":\"" + user + "\"");
            appService.publishRoom("irc", roomId, Visibility.PUBLIC);
        }
    }

    @Test
    void assertsOnlyKnownDevicesAndAllowedUsers(MatrixServer server) throws Exception {
        try (ApplicationService appService = applicationService(server)) {
            UserId user = appService.registerUser(localpart());
            MatrixClient device = appService.client(user, DeviceId.of("DEV1"));
            UserDataManagement deviceData = device.userDataManagement();

            assertThatExceptionOfType(MatrixException.class).isThrownBy(deviceData::whoAmI).returns("M_UNKNOWN_DEVICE",
                    MatrixException::getCode);
            assertThat(
                    send(server, "PUT", "/_matrix/client/v3/devices/DEV1" + asUser(user), AS_TOKEN, "{}").statusCode())
                    .isEqualTo(201);
            assertThat(device.userDataManagement().whoAmI().deviceId()).isEqualTo(DeviceId.of("DEV1"));
            // No User-Interactive Authentication is asked from an application service.
            MatrixClient owner = appService.client(user);
            owner.deviceManagement().deleteDevice(DeviceId.of("DEV1"));
            assertThat(owner.deviceManagement().listDevices()).isEmpty();
            assertThatExceptionOfType(MatrixException.class).isThrownBy(() -> appService.registerUser("outsider"))
                    .returns("M_EXCLUSIVE", MatrixException::getCode);
        }
    }

    @Test
    void cannotBePingedWithoutAUrl(MatrixServer server) {
        try (ApplicationService appService = applicationService(server)) {
            assertThatExceptionOfType(MatrixException.class).isThrownBy(() -> appService.ping("irc", null))
                    .returns("M_URL_NOT_SET", MatrixException::getCode);
        }
    }

    @Test
    void readsTheVersionsOfAVirtualUser(MatrixServer server) throws Exception {
        try (ApplicationService appService = applicationService(server)) {
            UserId user = appService.registerUser(localpart());
            HttpResponse<String> enabled = send(server, "PUT",
                    "/_synapse/admin/v1/experimental_features/" + encode(user.value()), adminToken(server),
                    "{\"features\":{\"msc3881\":true}}");
            assertThat(enabled.statusCode()).as(enabled.body()).isEqualTo(200);

            assertThat(appService.client(user).serverVersions().unstableFeatures()).containsEntry("org.matrix.msc3881",
                    true);
            assertThat(appService.senderClient().serverVersions().unstableFeatures())
                    .containsEntry("org.matrix.msc3881", false);
        }
    }

    /**
     * The specification excludes account management from identity assertion, but Synapse does not refuse it: the SDK
     * block is the only protection.
     */
    @Test
    void serverDoesNotRefuseAccountManagementWithIdentityAssertion(MatrixServer server) throws Exception {
        try (ApplicationService appService = applicationService(server)) {
            UserId user = appService.registerUser(localpart());
            String query = asUser(user);

            assertThat(send(server, "GET", "/_matrix/client/v3/account/3pid" + query, AS_TOKEN, null).statusCode())
                    .isEqualTo(200);
            assertThat(send(server, "POST", "/_matrix/client/v3/account/password" + query, AS_TOKEN,
                    "{\"new_password\":\"Pa55w0rd!xyz\"}").statusCode()).isEqualTo(500);
            assertThat(
                    send(server, "POST", "/_matrix/client/v3/account/deactivate" + query, AS_TOKEN, "{}").statusCode())
                    .isEqualTo(200);

            assertThat(adminView(server, user)).contains("\"deactivated\":true");
        }
    }

    /** Why the SDK refuses the mutual rooms of an application service: the server reads one parameter as both. */
    @Test
    void cannotNameAnotherUserOfMutualRooms(MatrixServer server) throws Exception {
        try (ApplicationService appService = applicationService(server)) {
            UserId user = appService.registerUser(localpart());
            UserId other = appService.registerUser(localpart());
            String path = "/_matrix/client/v1/mutual_rooms" + asUser(other);

            HttpResponse<String> asVirtualUser = send(server, "GET", path + "&user_id=" + encode(user.value()),
                    AS_TOKEN, null);
            HttpResponse<String> asSender = send(server, "GET", path, AS_TOKEN, null);

            assertThat(asVirtualUser.body()).contains("Duplicate user_id query parameter");
            // The sender asks about the other user, and the server acts as that user.
            assertThat(asSender.body()).contains("shared rooms with yourself");
        }
    }

    private ApplicationService applicationService(MatrixServer server) {
        return MatrixClientFactory.factory(server.baseUri()).jsonCodec(new Jackson2JsonCodec())
                .transport(homeserver.recording(new JdkHttpTransport())).applicationService(AS_TOKEN);
    }

    private static String localpart() {
        return "_irc_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static String asUser(UserId user) {
        return "?user_id=" + encode(user.value());
    }

    private static String adminView(MatrixServer server, UserId user) throws Exception {
        return send(server, "GET", "/_synapse/admin/v2/users/" + encode(user.value()), adminToken(server), null).body();
    }

    private static String adminToken(MatrixServer server) throws Exception {
        String login = "{\"type\":\"m.login.password\",\"identifier\":{\"type\":\"m.id.user\",\"user\":\""
                + server.username() + "\"},\"password\":\"" + server.password() + "\"}";
        return field(send(server, "POST", "/_matrix/client/v3/login", null, login).body(), "access_token");
    }

    private static HttpResponse<String> send(MatrixServer server, String method, String path, String token, String body)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(server.baseUri() + path)).method(method,
                body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String field(String json, String name) {
        Matcher matcher = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        assertThat(matcher.find()).as(json).isTrue();
        return matcher.group(1);
    }
}
