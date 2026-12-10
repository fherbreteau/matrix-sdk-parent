package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.space.SpaceChild;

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
    void constructsRecordsFromOrderedValuesAndCapturesTypedExtras() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("display_name", "Alice");
        source.put("unknown", "extra");
        BiFunction<Object, Type, Object> fallback = (value, type) -> value;

        Object mapped = ModelJsonMapper.fromJsonRecord(source, Fixture.class, fallback);

        assertThat(mapped).isEqualTo(new Fixture("Alice", Map.of("unknown", "extra")));
    }

    @Test
    void distinguishesExplicitNullFromAbsentAndNormalizesFields() {
        assertThat(ModelJsonMapper.isExplicitNull(ModelJsonMapper.ExplicitNull.INSTANCE)).isTrue();
        assertThat(ModelJsonMapper.isExplicitNull(null)).isFalse();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("via", null);
        payload.put("order", "not-valid-☃");
        payload.put("allow_ip_literals", "unexpected");
        var child = ModelJsonMapper.fromJsonRecord(payload, SpaceChild.class,
                (value, type) -> ModelJsonMapper.isExplicitNull(value) ? null : value);

        assertThat(child).isInstanceOf(SpaceChild.class);
        BiFunction<Object, Type, Object> normalizingFallback = (value, type) -> {
            if (ModelJsonMapper.isExplicitNull(value)) {
                if (type instanceof ParameterizedType parameterizedType && parameterizedType.getRawType() == List.class)
                    return List.of();
                if (type == String.class)
                    return "";
                return null;
            }
            return value;
        };
        Map<String, Object> nullVia = new LinkedHashMap<>();
        nullVia.put("via", null);
        assertThat(ModelJsonMapper.fromJsonRecord(nullVia, ViaFixture.class, normalizingFallback))
                .isEqualTo(new ViaFixture(List.of()));
        Map<String, Object> nullCandidate = new LinkedHashMap<>();
        nullCandidate.put("candidate", null);
        assertThat(ModelJsonMapper.fromJsonRecord(nullCandidate, CandidateFixture.class, normalizingFallback))
                .isEqualTo(new CandidateFixture(""));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("order", "valid-123"), OrderFixture.class,
                (value, type) -> value)).isEqualTo(new OrderFixture("valid-123"));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("alias", ""), AliasFixture.class, normalizingFallback))
                .isEqualTo(new AliasFixture(null));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("allow_ip_literals", "unexpected"), AllowIpFixture.class,
                (value, type) -> value)).isEqualTo(new AllowIpFixture(true));
    }

    private record TypedFixture(Map<String, RoomId> otherProperties) {
    }

    private record AliasFixture(String alias) {
    }

    private record ViaFixture(List<String> via) {
    }

    private record CandidateFixture(String candidate) {
    }

    private record OrderFixture(String order) {
    }

    private record AllowIpFixture(Boolean allowIpLiterals) {
    }

    private record NestedTypedFixture(Map<String, List<RoomId>> otherProperties) {
    }

    @Test
    void capturesTypedExtraProperties() {
        Map<String, Object> source = Map.of("room", "!room:example.org");
        Object mapped = ModelJsonMapper.fromJsonRecord(source, TypedFixture.class,
                (value, type) -> new RoomId((String) value));

        assertThat(mapped).isEqualTo(new TypedFixture(Map.of("room", new RoomId("!room:example.org"))));

        Map<String, Object> nested = Map.of("rooms", List.of("!first:example.org", "!second:example.org"));
        Object nestedMapped = ModelJsonMapper.fromJsonRecord(nested, NestedTypedFixture.class,
                (value, type) -> new RoomId((String) value));
        assertThat(nestedMapped).isEqualTo(new NestedTypedFixture(
                Map.of("rooms", List.of(new RoomId("!first:example.org"), new RoomId("!second:example.org")))));
    }

    @Test
    void convertsScalarCollectionsAndTemporalValues() {
        assertThat(ModelJsonMapper.toJsonValue(Duration.ofMillis(123))).isEqualTo(123L);
        assertThat(ModelJsonMapper.toJsonValue(TestState.JOINED)).isEqualTo("JOINED");
        assertThat(ModelJsonMapper.toJsonValue(new int[] { 1, 2 })).isEqualTo(List.of(1, 2));
        assertThat(ModelJsonMapper.toJsonValue(List.of("one", "two"))).isEqualTo(List.of("one", "two"));
        assertThat(ModelJsonMapper.toJsonValue(Map.of("time", Instant.parse("2024-01-01T00:00:00Z"))))
                .isEqualTo(Map.of("time", "2024-01-01T00:00:00Z"));
    }

    private enum TestState {
        JOINED
    }

    @Test
    void flattensAlternativeExtrasAndRejectsInvalidValues() {
        assertThat(ModelJsonMapper.toJsonValue(new OtherFixture(Map.of("key", "value"))))
                .isEqualTo(Map.of("key", "value"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.toJsonValue(new InvalidOtherFixture(Map.of(), "not-a-map")));
        assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.toJsonValue(Map.of("key", new Object())));
    }

    private record OtherFixture(Map<String, Object> other) {
    }

    private record InvalidOtherFixture(Map<String, Object> other, String otherProperties) {
    }

    @Test
    void mapsMatrixSpecificNames() {
        assertThat(ModelJsonMapper.toWireName("sdpMid")).isEqualTo("sdpMid");
        assertThat(ModelJsonMapper.toWireName("m_custom")).isEqualTo("m_custom");
        assertThat(ModelJsonMapper.toWireName("mTz")).isEqualTo("mTz");
        assertThat(ModelJsonMapper.toWireName("mTopic")).isEqualTo("mTopic");
        assertThat(ModelJsonMapper.explicitWireName("homeServer")).isEqualTo("m.homeserver");
        assertThat(ModelJsonMapper.explicitWireName("identityServer")).isEqualTo("m.identity_server");
        assertThat(ModelJsonMapper.explicitWireName("matrixImageSize")).isEqualTo("matrix:image:size");
        assertThat(ModelJsonMapper.explicitWireName("ogImage")).isEqualTo("og:image");
        assertThat(ModelJsonMapper.explicitWireName("mFullyRead")).isEqualTo("m.fully_read");
        assertThat(ModelJsonMapper.explicitWireName("mRead")).isEqualTo("m.read");
        assertThat(ModelJsonMapper.explicitWireName("mReadPrivate")).isEqualTo("m.read.private");
        assertThat(ModelJsonMapper.explicitWireName("_default")).isEqualTo("default");
        assertThat(ModelJsonMapper.explicitWireName("other")).isNull();
    }
}
