package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GenericTypesTest {

    record Holder<T>(T value, List<? extends T> bounded, Map<String, T> named) {
    }

    @Test
    @DisplayName("Resolves type variables in wildcards and nested parameterized types")
    void resolvesTypeArguments() {
        Object decoded = ModelJsonMapper.fromJsonValue(
                Map.of("value", "a", "bounded", List.of("b"), "named", Map.of("k", "d")),
                new TypeRef<Holder<String>>() {
                }.type(), (value, type) -> value);

        assertThat(decoded).isInstanceOfSatisfying(Holder.class, holder -> {
            assertThat(holder.value()).isEqualTo("a");
            assertThat(holder.bounded()).isEqualTo(List.of("b"));
            assertThat(holder.named()).isEqualTo(Map.of("k", "d"));
        });
    }
}
