package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class JsonCodecSerializationModeTest {

    @Test
    void requestModeDelegatesToExistingSerializeImplementation() {
        JsonCodec codec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return "request-json";
            }
        };

        assertThat(codec.serialize("payload", JsonSerializationMode.REQUEST)).isEqualTo("request-json");
    }

    @Test
    void strictModeFailsExplicitlyForLegacyCodecImplementations() {
        JsonCodec codec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return "request-json";
            }
        };

        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> codec.serialize("payload", JsonSerializationMode.CANONICAL_JSON));
    }

    @Test
    void byteMethodsRemainCompatibleWithLegacyCodecImplementations() {
        JsonCodec codec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return type.cast(json);
            }

            @Override
            public <T> String serialize(T value) {
                return "legacy-json";
            }
        };

        assertThat(codec.deserialize("é".getBytes(StandardCharsets.UTF_8), String.class)).isEqualTo("é");
        assertThat(codec.serializeToBytes("payload")).containsExactly("legacy-json".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void defaultSerializationModeRemainsAvailableForLegacyCodecImplementations() {
        JsonCodec codec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return "legacy-json";
            }
        };

        assertThat(codec.serialize("payload")).isEqualTo("legacy-json");
    }
}
