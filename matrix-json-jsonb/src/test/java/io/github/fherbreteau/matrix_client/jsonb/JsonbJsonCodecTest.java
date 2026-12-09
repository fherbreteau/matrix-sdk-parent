package io.github.fherbreteau.matrix_client.jsonb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.presence.Presence;

class JsonbJsonCodecTest {

    private final JsonbJsonCodec codec = new JsonbJsonCodec();

    private record Fixture(String displayName, Map<String, Object> otherProperties) {
    }

    @Test
    void parsesGenericTypesAndWireNames() {
        List<String> values = codec.deserialize("[\"one\",\"two\"]", new TypeRef<List<String>>() {
        });
        assertThat(values).containsExactly("one", "two");
    }

    @Test
    void serializesRecordsAndFlattensExtraProperties() {
        assertThat(codec.serialize(new Fixture("A room", Map.of("custom", true))))
                .isEqualTo("{\"custom\":true,\"display_name\":\"A room\"}");
        assertThat(codec.serialize(Presence.ONLINE)).isEqualTo("\"ONLINE\"");
    }

    @Test
    void serializesAndDeserializesUtf8AndModes() {
        byte[] bytes = codec.serializeToBytes("München");
        assertThat(new String(bytes, java.nio.charset.StandardCharsets.UTF_8)).isEqualTo("\"München\"");
        assertThat(codec.deserialize("\"@alice:example.org\"", UserId.class).toString())
                .isEqualTo("@alice:example.org");
        assertThat(codec.serialize(Map.of("n", 1.5), JsonSerializationMode.REQUEST)).isEqualTo("{\"n\":1.5}");
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(Map.of("n", 1.5), JsonSerializationMode.CANONICAL_JSON));
    }

    @Test
    void registersProviderWithServiceLoader() {
        assertThat(ServiceLoader.load(JsonCodec.class).stream().map(ServiceLoader.Provider::get))
                .anyMatch(provider -> provider.getClass() == JsonbJsonCodec.class);
    }
}
