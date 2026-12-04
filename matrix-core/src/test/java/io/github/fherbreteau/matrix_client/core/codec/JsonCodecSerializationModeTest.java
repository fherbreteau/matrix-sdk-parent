package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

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
