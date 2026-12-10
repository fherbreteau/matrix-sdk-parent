package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.RoomId;

class ModelJsonMapperTest {
    private record Fixture(String displayName, Map<String, Object> otherProperties) {
    }

    @Test
    void convertsRecordsAndFlattensExtrasInInsertionOrder() {
        Map<String, Object> extras = new LinkedHashMap<>();
        extras.put("extra", List.of(new RoomId("!room:example.org")));

        Object converted = ModelJsonMapper.toJsonValue(new Fixture("Alice", extras));

        assertThat(converted).isEqualTo(Map.of("display_name", "Alice", "extra", List.of("!room:example.org")));
        assertThat(((Map<?, ?>) converted).keySet().stream().map(Object::toString).toList())
                .containsExactly("display_name", "extra");
    }

    @Test
    void rejectsNonStringMapKeys() {
        assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.toJsonValue(Map.of(1, "value")));
    }

    @Test
    void mapsMatrixSpecificNames() {
        assertThat(ModelJsonMapper.toWireName("sdpMid")).isEqualTo("sdpMid");
        assertThat(ModelJsonMapper.explicitWireName("homeServer")).isEqualTo("m.homeserver");
    }
}
