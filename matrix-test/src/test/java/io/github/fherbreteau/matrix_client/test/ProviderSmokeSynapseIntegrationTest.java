package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.gson.GsonJsonCodec;
import io.github.fherbreteau.matrix_client.http.apache5.Apache5HttpTransport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.http.okhttp.OkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.jackson3.Jackson3JsonCodec;
import io.github.fherbreteau.matrix_client.jsonb.JsonbJsonCodec;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Feature;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.RequiresFeatures;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** One short scenario with every pair of HTTP transport and JSON codec. */
@BaselineMatrix
@RequiresFeatures({ Feature.REGISTRATION, Feature.MEDIA_REPOSITORY })
class ProviderSmokeSynapseIntegrationTest {

    private static final Map<String, Supplier<Transport>> TRANSPORTS = Map.of("JDK", JdkHttpTransport::new, "OkHttp",
            OkHttpTransport::new, "Apache 5", Apache5HttpTransport::new);
    private static final Map<String, Supplier<JsonCodec>> CODECS = Map.of("Jackson 2", Jackson2JsonCodec::new,
            "Jackson 3", Jackson3JsonCodec::new, "Gson", GsonJsonCodec::new, "JSON-B", JsonbJsonCodec::new);

    @TestFactory
    Stream<DynamicTest> everyProviderPair(Homeserver server) {
        return TRANSPORTS.entrySet().stream().flatMap(transport -> CODECS.entrySet().stream().map(codec -> {
            String pair = transport.getKey() + " with " + codec.getKey();
            return DynamicTest.dynamicTest(pair,
                    () -> scenario(pair, server, transport.getValue().get(), codec.getValue().get()));
        }));
    }

    private static void scenario(String pair, Homeserver server, Transport transport, JsonCodec codec) {
        TestUser user = server.register();
        try (MatrixClient client = server.factory().jsonCodec(codec).transport(server.recording(transport))
                .withUsernamePassword(user.localpart(), user.password()).build()) {
            assertThat(client.userDataManagement().whoAmI().userId()).isEqualTo(user.userId());
            RoomManagement room = client.getRoomById(Homeserver.createPrivateRoom(user).roomId());
            EventId sent = room.sendMessage(Homeserver.unique("txn"),
                    new TextMessage("smoke", null, null, null, null, null, null));

            SyncResponse sync = client.syncClient().syncImmediate(null, null, null, null, null);

            assertThat(sync.rooms().join()).containsKey(room.roomId());
            assertThat(room.getEvent(sent).eventId()).isEqualTo(sent);
            byte[] content = "smoke media".getBytes(StandardCharsets.UTF_8);
            URI mxc = client.mediaManagement().upload(content, "text/plain", "smoke.txt");
            Response download = client.mediaManagement().download(mxc.getAuthority(), mxc.getPath().substring(1),
                    false);
            assertThat(download.binaryBody()).isEqualTo(content);
        } catch (Exception | AssertionError e) {
            throw new AssertionError("The scenario failed with " + pair, e);
        }
    }
}
