package io.github.fherbreteau.matrix_client.gson;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;

class GsonJsonCodecTest {
    private final GsonJsonCodec codec = new GsonJsonCodec();

    @Test
    void deserializesModelsAndParameterizedTypes() {
        WhoAmIResponse response = codec.deserialize(
                "{\"device_id\":\"D\",\"is_guest\":false,\"user_id\":\"@a:example.org\"}", WhoAmIResponse.class);
        assertThat(response.userId()).isEqualTo(new UserId("@a:example.org"));
        assertThat(codec.deserialize("[1,2]", new TypeRef<List<Integer>>() {
        })).containsExactly(1, 2);
    }

    @Test
    void serializesIdentifiersWithCoreWriterAndRegistersService() {
        assertThat(codec.serialize(Map.of("room", new RoomId("!r:example.org")), JsonSerializationMode.REQUEST))
                .isEqualTo("{\"room\":\"!r:example.org\"}");
        assertThat(ServiceLoader.load(JsonCodec.class).stream().map(ServiceLoader.Provider::get)
                .anyMatch(GsonJsonCodec.class::isInstance)).isTrue();
    }
}
