package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules;
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules.JoinRule;
import io.github.fherbreteau.matrix_client.test.EnableMatrix.RateLimit;
import io.github.fherbreteau.matrix_client.test.EnableMatrix.RateLimitName;

/**
 * What Synapse does with join rules that the version of a room does not support, and how the SDK checks them. The raw
 * requests show the behaviour of the server when the SDK check is not there.
 */
@EnableMatrix(image = "matrixdotorg/synapse:v1.164.1", testUserAdmin = true, rateLimits = {
        @RateLimit(name = RateLimitName.LOGIN_ADDRESS, perSecond = 100, burstCount = 100),
        @RateLimit(name = RateLimitName.LOGIN_ACCOUNT, perSecond = 100, burstCount = 100),
        @RateLimit(name = RateLimitName.ROOM_CREATION, perSecond = 100, burstCount = 100),
        @RateLimit(name = RateLimitName.JOINS_LOCAL, perSecond = 100, burstCount = 100),
        @RateLimit(name = RateLimitName.MESSAGE, perSecond = 100, burstCount = 100) })
class RoomVersionSynapseIntegrationTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @Test
    void acceptsAKnockRuleWithoutEffectInAnOlderRoom(MatrixServer server) throws Exception {
        String owner = login(server);
        String roomId = createRoom(server, owner, "6");

        assertThat(setJoinRules(server, owner, roomId, "{\"join_rule\":\"knock\"}").statusCode()).isEqualTo(200);

        HttpResponse<String> knock = send(server, "POST", "/_matrix/client/v3/knock/" + encode(roomId),
                register(server), "{}");
        // Synapse 1.164.1 answers 500 rather than a Matrix refusal; only the failure matters here.
        assertThat(knock.statusCode()).isGreaterThanOrEqualTo(400);
    }

    @Test
    void acceptsRestrictedRulesWithoutEffectInAnOlderRoom(MatrixServer server) throws Exception {
        String owner = login(server);
        String guest = register(server);
        String space = createRoom(server, owner, "10");
        assertThat(setJoinRules(server, owner, space, "{\"join_rule\":\"public\"}").statusCode()).isEqualTo(200);
        assertThat(send(server, "POST", "/_matrix/client/v3/join/" + encode(space), guest, "{}").statusCode())
                .isEqualTo(200);
        String allow = "\"allow\":[{\"type\":\"m.room_membership\",\"room_id\":\"" + space + "\"}]}";

        assertRuleWithoutEffect(server, owner, guest, "7", "{\"join_rule\":\"restricted\"," + allow);
        assertRuleWithoutEffect(server, owner, guest, "9", "{\"join_rule\":\"knock_restricted\"," + allow);
    }

    @Test
    void refusesLocallyWhatTheRoomCannotDoAndSendsTheRest(MatrixServer server) throws Exception {
        String owner = login(server);
        RoomId older = RoomId.of(createRoom(server, owner, "6"));
        RoomId recent = RoomId.of(createRoom(server, owner, "10"));
        JoinRules knock = new JoinRules(null, JoinRule.KNOCK, null);

        try (MatrixClient client = VersionCompatibilityScenarios.client(server)) {
            RoomManagement olderRoom = client.getRoomById(older);

            assertThatExceptionOfType(RoomUpgradeRequiredMatrixException.class)
                    .isThrownBy(() -> olderRoom.sendState("", knock));
            RoomIdOrAlias olderId = RoomIdOrAlias.of(older.value());
            assertThatExceptionOfType(RoomUpgradeRequiredMatrixException.class)
                    .isThrownBy(() -> client.knockRoom(olderId, null, null));
            assertThat(client.getRoomById(recent).sendState("", knock)).isNotNull();
        }
    }

    @Test
    void sendsAKnockWhenTheVersionIsNotReadable(MatrixServer server) throws Exception {
        RoomId older = RoomId.of(createRoom(server, login(server), "6"));
        String outsider = "outsider_" + UUID.randomUUID().toString().replace("-", "");
        register(server, outsider);

        try (MatrixClient client = VersionCompatibilityScenarios.client(server, outsider, "password-" + outsider)) {
            RoomIdOrAlias olderId = RoomIdOrAlias.of(older.value());
            assertThatExceptionOfType(ForbiddenMatrixException.class)
                    .isThrownBy(() -> client.knockRoom(olderId, null, null));
        }
    }

    private static void assertRuleWithoutEffect(MatrixServer server, String owner, String guest, String version,
            String rules) throws Exception {
        String roomId = createRoom(server, owner, version);

        assertThat(setJoinRules(server, owner, roomId, rules).statusCode()).isEqualTo(200);
        assertThat(send(server, "POST", "/_matrix/client/v3/join/" + encode(roomId), guest, "{}").statusCode())
                .isEqualTo(403);
    }

    private static HttpResponse<String> setJoinRules(MatrixServer server, String token, String roomId, String content)
            throws Exception {
        return send(server, "PUT", "/_matrix/client/v3/rooms/" + encode(roomId) + "/state/m.room.join_rules/", token,
                content);
    }

    private static String createRoom(MatrixServer server, String token, String version) throws Exception {
        HttpResponse<String> response = send(server, "POST", "/_matrix/client/v3/createRoom", token,
                "{\"room_version\":\"" + version + "\"}");
        assertThat(response.statusCode()).isEqualTo(200);
        return field(response.body(), "room_id");
    }

    private static String login(MatrixServer server) throws Exception {
        return login(server, server.username(), server.password());
    }

    private static String login(MatrixServer server, String user, String password) throws Exception {
        String body = "{\"type\":\"m.login.password\",\"identifier\":{\"type\":\"m.id.user\",\"user\":\"" + user
                + "\"},\"password\":\"" + password + "\"}";
        return field(send(server, "POST", "/_matrix/client/v3/login", null, body).body(), "access_token");
    }

    /** Creates a user through the admin API of Synapse and returns an access token for it. */
    private static String register(MatrixServer server) throws Exception {
        String username = "guest_" + UUID.randomUUID().toString().replace("-", "");
        register(server, username);
        return login(server, username, "password-" + username);
    }

    private static void register(MatrixServer server, String username) throws Exception {
        HttpResponse<String> response = send(server, "PUT",
                "/_synapse/admin/v2/users/" + encode("@" + username + ":localhost"), login(server),
                "{\"password\":\"password-" + username + "\"}");
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
    }

    private static HttpResponse<String> send(MatrixServer server, String method, String path, String token, String body)
            throws Exception {
        URI uri = URI.create(server.baseUri().toString().replaceAll("/$", "") + path);
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String field(String json, String name) {
        Matcher matcher = Pattern.compile("\"" + name + "\":\\s*\"([^\"]+)\"").matcher(json);
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
