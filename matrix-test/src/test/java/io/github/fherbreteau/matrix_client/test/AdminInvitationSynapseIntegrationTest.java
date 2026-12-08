package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;

@EnableMatrix(image = "matrixdotorg/synapse:v1.164.1", adminsOnlyInvitations = true, testUserAdmin = false, enabled = true)
public class AdminInvitationSynapseIntegrationTest {
    private static String extractAccessToken(String json) {
        String tokenField = "\"access_token\":\"";
        int fieldPosition = json.indexOf(tokenField);
        assertThat(fieldPosition).isGreaterThanOrEqualTo(0);
        int tokenStart = fieldPosition + tokenField.length();
        int tokenEnd = json.indexOf('"', tokenStart);
        assertThat(tokenEnd).isGreaterThan(tokenStart);
        return json.substring(tokenStart, tokenEnd);
    }

    @Test
    void configuresAdminOnlyLocalInvitations(MatrixServer matrixServer) throws Exception {
        String body = "{\"type\":\"m.login.password\",\"identifier\":{\"type\":\"m.id.user\",\"user\":\""
                + matrixServer.username() + "\"},\"password\":\"" + matrixServer.password() + "\"}";
        HttpRequest loginRequest = HttpRequest.newBuilder(matrixServer.baseUri().resolve("/_matrix/client/v3/login"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> loginResponse = HttpClient.newHttpClient().send(loginRequest,
                HttpResponse.BodyHandlers.ofString());
        assertThat(loginResponse.statusCode()).isEqualTo(200);
        String accessToken = extractAccessToken(loginResponse.body());
        String roomBody = "{\"preset\":\"private_chat\"}";
        HttpRequest roomRequest = HttpRequest
                .newBuilder(matrixServer.baseUri().resolve("/_matrix/client/v3/createRoom"))
                .header("Authorization", "Bearer " + accessToken).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(roomBody)).build();
        HttpResponse<String> roomResponse = HttpClient.newHttpClient().send(roomRequest,
                HttpResponse.BodyHandlers.ofString());

        assertThat(matrixServer.adminsOnlyInvitations()).isTrue();
        assertThat(roomResponse.statusCode()).isEqualTo(200);
    }
}
