package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.HashMap;
import java.util.Collection;
import java.util.ArrayList;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AbstractNeutralJsonCodecTest {

    record Sample(String displayName, Integer count, boolean enabled) {
    }

    private static <T> T convert(Object neutral, Class<T> type) {
        return new AbstractNeutralJsonCodec() {
            @Override
            protected Object parse(String json) {
                return neutral;
            }
        }.deserialize("{}".getBytes(StandardCharsets.UTF_8), type);
    }

    @Test
    @DisplayName("Converts neutral scalars to the requested types")
    void convertsScalars() {
        assertThat(convert("text", String.class)).isEqualTo("text");
        assertThat(convert("text", Object.class)).isEqualTo("text");
        assertThat(convert(BigInteger.TWO, Integer.class)).isEqualTo(2);
        assertThat(convert(BigInteger.TWO, BigDecimal.class)).isEqualByComparingTo("2");
        assertThat(convert(BigDecimal.ONE, Float.class)).isEqualTo(1f);
        assertThat(convert(BigDecimal.ONE, Double.class)).isEqualTo(1d);
        assertThat(convert("https://example.org", URI.class)).isEqualTo(URI.create("https://example.org"));
        assertThatThrownBy(() -> convert(BigInteger.TWO, Instant.class)).isInstanceOf(CodecMatrixException.class);
        assertThat(convert("1970-01-01T00:00:00Z", Instant.class)).isEqualTo(Instant.EPOCH);
        assertThat(convert(BigInteger.TWO, Duration.class)).isEqualTo(Duration.ofMillis(2));
        assertThat(convert("PT1S", Duration.class)).isEqualTo(Duration.ofSeconds(1));
    }

    @Test
    @DisplayName("Converts model specific values")
    void convertsModelValues() {
        assertThat(convert("1", CallVersion.class)).isEqualTo(new CallVersion.StringVersion("1"));
        assertThat(convert(BigInteger.ONE, CallVersion.class)).isEqualTo(new CallVersion.IntegerVersion(1));
        assertThat(convert("a", PushValue.class)).isEqualTo(new PushValue.StringValue("a"));
        assertThat(convert(true, PushValue.class)).isEqualTo(new PushValue.BooleanValue(true));
        assertThat(convert(BigInteger.ONE, PushValue.class)).isEqualTo(new PushValue.IntegerValue(1));
        assertThat(convert(null, PushValue.class)).isEqualTo(new PushValue.NullValue());
        assertThat(convert("notify", PushAction.class)).isEqualTo(new PushAction.Notify());
        assertThat(convert(null, IdentityServer.BaseUrl.class))
                .isInstanceOf(IdentityServer.BaseUrl.NoIdentityServer.class);
        assertThat(convert("https://example.org", IdentityServer.BaseUrl.class))
                .isInstanceOf(IdentityServer.BaseUrl.Url.class);
        assertThat(convert("@alice:example.org", UserId.class)).hasToString("@alice:example.org");
    }

    @Test
    @DisplayName("Converts arrays, containers and records")
    void convertsStructures() {
        assertThat(convert(List.of("a"), String[].class)).containsExactly("a");
        assertThat(convert(List.of("a"), List.class)).containsExactly("a");
        assertThat(convert(Map.of("display_name", "Alice", "count", BigInteger.ONE, "enabled", true), Sample.class))
                .isEqualTo(new Sample("Alice", 1, true));
    }

    @Test
    @DisplayName("Rejects values which do not match the requested type")
    void rejectsMismatches() {
        List<Map.Entry<Object, Class<?>>> mismatches = List.of(Map.entry(BigInteger.ONE, String.class),
                Map.entry("1", BigDecimal.class), Map.entry("1", double.class),
                Map.entry(BigInteger.ONE, Thread.State.class), Map.entry(List.of(), PushValue.class),
                Map.entry("a", Sample.class), Map.entry("a", Thread.class), Map.entry("", RoomAlias.class));
        for (var mismatch : mismatches) {
            Object neutral = mismatch.getKey();
            Class<?> type = mismatch.getValue();
            assertThatThrownBy(() -> convert(neutral, type)).isInstanceOf(CodecMatrixException.class);
        }
        assertThatThrownBy(() -> convert(null, boolean.class)).isInstanceOf(CodecMatrixException.class);
    }

    private static AbstractNeutralJsonCodec codec(Object neutral) {
        return new AbstractNeutralJsonCodec() {
            @Override
            protected Object parse(String json) {
                return neutral;
            }
        };
    }

    @Test
    @DisplayName("Supports every deserialization and serialization overload")
    void supportsOverloads() {
        AbstractNeutralJsonCodec codec = codec(List.of("a"));
        TypeRef<List<String>> strings = new TypeRef<>() {
        };
        byte[] document = "[]".getBytes(StandardCharsets.UTF_8);
        assertThat(codec.deserialize("[]", List.class)).containsExactly("a");
        assertThat(codec.deserialize("[]", strings)).containsExactly("a");
        assertThat(codec.deserialize(document, strings)).containsExactly("a");
        Map<String, Object> value = Map.of("a", 1);
        assertThat(codec.serialize(value)).isEqualTo("{\"a\":1}");
        assertThat(codec.serialize(value, JsonSerializationMode.REQUEST)).isEqualTo("{\"a\":1}");
        assertThat(codec.serializeToBytes(value)).asString(StandardCharsets.UTF_8).isEqualTo("{\"a\":1}");
        assertThat(codec.serializeToBytes(value, JsonSerializationMode.REQUEST)).asString(StandardCharsets.UTF_8)
                .isEqualTo("{\"a\":1}");
    }

    @Test
    @DisplayName("Reports unserializable values as codec exceptions")
    void reportsSerializationFailures() {
        AbstractNeutralJsonCodec codec = codec(null);
        Object unsupported = new Object();
        assertThatThrownBy(() -> codec.serialize(unsupported)).isInstanceOf(CodecMatrixException.class);
        Map<String, Object> notCanonical = Map.of("a", 1.5);
        assertThatThrownBy(() -> codec.serialize(notCanonical, JsonSerializationMode.CANONICAL_JSON))
                .isInstanceOf(CodecMatrixException.class);
    }

    @Test
    @DisplayName("Converts enums, null values and remaining scalar forms")
    void convertsRemainingForms() {
        assertThat(convert("join", Membership.class)).isEqualTo(Membership.JOIN);
        assertThat(convert(true, Boolean.class)).isTrue();
        assertThat(convert(BigInteger.TWO, BigInteger.class)).isEqualTo(BigInteger.TWO);
        assertThat(convert(2, BigDecimal.class)).isEqualByComparingTo("2");
        assertThat(convert(null, String.class)).isNull();
        assertThatThrownBy(() -> convert("unknown", Membership.class)).isInstanceOf(CodecMatrixException.class);
        assertThatThrownBy(() -> convert(BigInteger.ONE, Membership.class)).isInstanceOf(CodecMatrixException.class);
    }

    @Test
    @DisplayName("Accepts only the collection types it can honor")
    void convertsSupportedCollectionTypes() {
        List<String> list = List.of("a");
        Map<String, Object> map = Map.of("a", "b");
        assertThat(convert(map, Map.class)).isSameAs(map);
        assertThat(convert(list, List.class)).isSameAs(list);
        assertThat(convert(list, Collection.class)).isSameAs(list);
        assertThat(convert(list, Iterable.class)).isSameAs(list);
        assertThat(convert(list, Set.class)).containsExactly("a");
        List<Map.Entry<Object, Class<?>>> rejected = List.of(Map.entry(list, Map.class), Map.entry(map, List.class),
                Map.entry(map, Set.class), Map.entry(map, Collection.class), Map.entry(map, Iterable.class),
                Map.entry(map, HashMap.class), Map.entry(list, ArrayList.class));
        for (var mismatch : rejected) {
            Object neutral = mismatch.getKey();
            Class<?> type = mismatch.getValue();
            assertThatThrownBy(() -> convert(neutral, type)).isInstanceOf(CodecMatrixException.class);
        }
    }

    record Times(Instant at, List<Instant> history, Instant[] array) {
    }

    @Test
    @DisplayName("Reads and writes the timestamps of records as epoch milliseconds")
    void convertsRecordTimestamps() {
        Map<String, Object> neutral = Map.of("at", BigInteger.ONE, "history", List.of(BigInteger.TWO));
        Times times = convert(neutral, Times.class);

        assertThat(times.at()).isEqualTo(Instant.ofEpochMilli(1));
        assertThat(times.history()).containsExactly(Instant.ofEpochMilli(2));
        assertThat(codec(null).serialize(new Times(Instant.ofEpochMilli(1), List.of(Instant.ofEpochMilli(2)), null)))
                .isEqualTo("{\"array\":null,\"at\":1,\"history\":[2]}");
        assertThat(codec(null).serialize(Instant.EPOCH)).isEqualTo("\"1970-01-01T00:00:00Z\"");
    }
}
