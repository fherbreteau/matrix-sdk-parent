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
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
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
        assertThat(convert(BigInteger.TWO, Instant.class)).isEqualTo(Instant.ofEpochMilli(2));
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
            assertThatThrownBy(() -> convert(mismatch.getKey(), mismatch.getValue()))
                    .isInstanceOf(CodecMatrixException.class);
        }
        assertThatThrownBy(() -> convert(null, boolean.class)).isInstanceOf(CodecMatrixException.class);
    }
}
