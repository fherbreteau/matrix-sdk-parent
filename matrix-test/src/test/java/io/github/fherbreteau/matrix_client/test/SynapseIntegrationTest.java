package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.Test;

@EnableMatrix(image = "matrixdotorg/synapse:v1.164.1")
public class SynapseIntegrationTest {
    @Test
    void createsTestAccountAndAllowsLogin(MatrixServer matrixServer) throws Exception {
        String body = "{\"type\":\"m.login.password\",\"identifier\":{\"type\":\"m.id.user\",\"user\":\""
                + matrixServer.username() + "\"},\"password\":\"" + matrixServer.password() + "\"}";
        HttpRequest request = HttpRequest.newBuilder(matrixServer.baseUri().resolve("/_matrix/client/v3/login"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();

        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"user_id\":\"" + matrixServer.username() + "\"");
    }

    @Test
    void exposesAdminTestAccount(MatrixServer matrixServer) {
        assertThat(matrixServer.username()).startsWith("@test_");
        assertThat(matrixServer.password()).isNotBlank();
        assertThat(matrixServer.testUserAdmin()).isFalse();
    }

    @Test
    void servesMatrixVersions(MatrixServer matrixServer) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(matrixServer.baseUri() + "/_matrix/client/versions"))
                .timeout(Duration.ofSeconds(10)).GET().build();

        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"versions\"");
    }
}
