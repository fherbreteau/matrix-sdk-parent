package io.github.fherbreteau.matrix_client.tck.codec;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.OAuthErrorBody;
import io.github.fherbreteau.matrix_client.gson.GsonJsonCodec;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.jackson3.Jackson3JsonCodec;
import io.github.fherbreteau.matrix_client.jsonb.JsonbJsonCodec;
import io.github.fherbreteau.matrix_client.model.auth.ClientRegistrationRequest;
import io.github.fherbreteau.matrix_client.model.auth.ClientRegistrationResponse;
import io.github.fherbreteau.matrix_client.model.auth.DeviceAuthorizationResponse;
import io.github.fherbreteau.matrix_client.model.auth.OAuthApplicationType;
import io.github.fherbreteau.matrix_client.model.auth.OAuthTokenResponse;

/** Wire names of the OAuth 2.0 records with every codec. */
class OAuthModelContractTest {

    private static Stream<DynamicTest> forEachCodec(Consumer<JsonCodec> test) {
        return Stream.of(new Jackson2JsonCodec(), new Jackson3JsonCodec(), new GsonJsonCodec(), new JsonbJsonCodec())
                .map(codec -> DynamicTest.dynamicTest(codec.getClass().getSimpleName(), () -> test.accept(codec)));
    }

    @TestFactory
    Stream<DynamicTest> decodesTokensAndDeviceAuthorization() {
        return forEachCodec(this::decodesTokensAndDeviceAuthorizationWith);
    }

    private void decodesTokensAndDeviceAuthorizationWith(JsonCodec codec) {
        assertThat(codec.deserialize("""
                {"access_token":"a","token_type":"Bearer","expires_in":299,"refresh_token":"r","scope":"s","x":1}
                """, OAuthTokenResponse.class)).isEqualTo(new OAuthTokenResponse("a", "Bearer", 299L, "r", "s"));
        assertThat(codec.deserialize("""
                {"device_code":"d","user_code":"u","verification_uri":"https://auth.example/link",
                 "verification_uri_complete":"https://auth.example/link?code=u","expires_in":1800,"interval":5}
                """, DeviceAuthorizationResponse.class)).isEqualTo(new DeviceAuthorizationResponse("d", "u",
                URI.create("https://auth.example/link"), URI.create("https://auth.example/link?code=u"), 1800L, 5L));
        assertThat(codec.deserialize("{\"error\":\"slow_down\",\"error_description\":\"later\"}", OAuthErrorBody.class))
                .isEqualTo(new OAuthErrorBody("slow_down", "later"));
    }

    @TestFactory
    Stream<DynamicTest> writesAndReadsClientMetadata() {
        return forEachCodec(this::writesAndReadsClientMetadataWith);
    }

    private void writesAndReadsClientMetadataWith(JsonCodec codec) {
        ClientRegistrationRequest request = new ClientRegistrationRequest(OAuthApplicationType.NATIVE, "App",
                URI.create("https://app.example"), List.of("authorization_code", "refresh_token"), null, null,
                List.of(URI.create("com.example.app:/callback")), List.of("code"), "none", null,
                Map.of("client_name#fr", "Application"));

        String json = codec.serialize(request);

        assertThat(json)
                .contains("\"application_type\":\"native\"", "\"client_uri\":\"https://app.example\"",
                        "\"token_endpoint_auth_method\":\"none\"", "\"client_name#fr\":\"Application\"")
                .doesNotContain("logo_uri", "otherProperties");
        ClientRegistrationResponse response = codec.deserialize(json.replaceFirst("\\{", "{\"client_id\":\"id\","),
                ClientRegistrationResponse.class);
        assertThat(response.clientId()).isEqualTo("id");
        assertThat(response.redirectUris()).isEqualTo(request.redirectUris());
        assertThat(response.otherProperties()).isEqualTo(request.otherProperties());
    }
}
