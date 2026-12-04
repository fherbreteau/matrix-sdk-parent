package io.github.fherbreteau.matrix_client.jackson2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.receipt.SetReadMarkersRequest;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.thirdparty.Protocol;

class Jackson2JsonCodecTest {

    private final Jackson2JsonCodec codec = new Jackson2JsonCodec();

    private record RecordFixture(String displayName, Map<String, Object> otherProperties) {
    }

    private record SimpleRecord(String value) {
    }

    @Test
    void deserializesRecordsWithSnakeCaseAndIdentifiers() {
        WhoAmIResponse response = codec.deserialize(
                "{\"device_id\":\"DEVICE\",\"is_guest\":false,\"user_id\":\"@alice:example.org\"}",
                WhoAmIResponse.class);

        assertThat(response.deviceId().value()).isEqualTo("DEVICE");
        assertThat(response.isGuest()).isFalse();
        assertThat(response.userId()).isEqualTo(new UserId("@alice:example.org"));
    }

    @Test
    void decodesParameterizedListsAndMaps() {
        List<Protocol> protocols = codec.deserialize(
                "[{\"user_fields\":[\"nick\"],\"location_fields\":[],"
                        + "\"icon\":\"https://example.org/icon\",\"field_types\":{},\"instances\":[]}]",
                new TypeRef<List<Protocol>>() {
                });
        Map<String, Protocol> byName = codec.deserialize("{\"irc\":{\"user_fields\":[\"nick\"],"
                + "\"location_fields\":[],\"icon\":\"https://example.org/icon\",\"field_types\":{},"
                + "\"instances\":[]}}", new TypeRef<Map<String, Protocol>>() {
                });

        assertThat(protocols).hasSize(1).first().extracting(Protocol::userFields).isEqualTo(List.of("nick"));
        assertThat(byName).containsKey("irc").extractingByKey("irc").isInstanceOf(Protocol.class);
    }

    @Test
    void preservesOrderedNestedMapsForEventContent() {
        String json = "{\"content\":{\"z\":1,\"a\":{\"second\":true,\"first\":null}},"
                + "\"event_id\":\"$event:example.org\",\"origin_server_ts\":\"2024-01-01T00:00:00Z\","
                + "\"room_id\":\"!room:example.org\",\"sender\":\"@alice:example.org\",\"type\":\"x.test\"}";
        Map<String, Object> content = codec.deserialize(json, ClientEvent.class).content();

        assertThat(content.keySet().stream().toList()).containsExactly("z", "a");
        Map<?, ?> nested = (Map<?, ?>) content.get("a");
        assertThat(nested.keySet().stream().map(Object::toString).toList()).containsExactly("second", "first");
        assertThat(content.get("z")).isInstanceOf(Number.class);
    }

    @Test
    void capturesUnknownPropertiesAndFlattensThemOnSerialization() {
        ServerDiscoveryInformation discovery = codec.deserialize(
                "{\"m.homeserver\":{\"base_url\":\"https://hs.example\"}," + "\"custom\":{\"enabled\":true}}",
                ServerDiscoveryInformation.class);

        assertThat(discovery.other()).containsEntry("custom", Map.of("enabled", true));
        assertThat(codec.serialize(discovery)).contains("\"custom\":{\"enabled\":true}").doesNotContain("\"other\"");
    }

    @Test
    void serializesIdentifiersAndCanonicalObjects() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("b", new RoomId("!room:example.org"));
        value.put("a", "é");

        assertThat(codec.serialize(value)).isEqualTo("{\"a\":\"é\",\"b\":\"!room:example.org\"}");
    }

    @Test
    void serializesSupportedMatrixJavaTimeValues() {
        assertThat(codec.serialize(URI.create("https://example.org"))).isEqualTo("\"https://example.org\"");
        assertThat(codec.serialize(Instant.parse("2024-01-01T00:00:00Z"))).isEqualTo("\"2024-01-01T00:00:00Z\"");
        assertThat(codec.serialize(Duration.ofMillis(123))).isEqualTo("123");
    }

    @Test
    void rejectsMalformedJsonAndNonFiniteNumbers() {
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{", WhoAmIResponse.class));
        assertThat(codec.serialize(Map.of("fraction", 1.5))).isEqualTo("{\"fraction\":1.5}");
        Map<String, Object> data = Map.of("non_finite", Double.NaN);
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(data));
    }

    @Test
    void retainsUnknownEventContentAsRawData() {
        UnknownEventContent unknown = codec.deserialize("{\"type\":\"x.unknown\",\"content\":{\"n\":1}}",
                UnknownEventContent.class);

        assertThat(unknown.type()).isEqualTo("x.unknown");
        assertThat(unknown.content()).containsEntry("n", 1);
    }

    @Test
    void serializesRecordPropertiesAndFlattensAdditionalProperties() {
        RecordFixture fixture = new RecordFixture("A room", Map.of("custom", true));

        assertThat(codec.serialize(fixture)).isEqualTo("{\"custom\":true,\"display_name\":\"A room\"}");
        assertThat(codec.deserialize("{\"display_name\":\"A room\",\"custom\":true}", RecordFixture.class))
                .isEqualTo(fixture);
    }

    @Test
    void decodesNumericInstantAndIsoOrNumericDuration() {
        assertThat(codec.deserialize("1704067200000", Instant.class)).isEqualTo(Instant.parse("2024-01-01T00:00:00Z"));
        assertThat(codec.deserialize("123", Duration.class)).isEqualTo(Duration.ofMillis(123));
        assertThat(codec.deserialize("\"PT1.5S\"", Duration.class)).isEqualTo(Duration.ofMillis(1500));
    }

    @Test
    void rejectsUnsupportedGenericTypeShapesAndDuplicateKeys() {
        TypeRef<List<String>> listTypeRef = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", listTypeRef));
        TypeRef<Map<String, Integer>> mapTypeRef = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{\"a\":1,\"a\":2}", mapTypeRef));
    }

    @Test
    void supportsClassTokensAndJsonNull() {
        assertThat(codec.deserialize("\"value\"", TypeRef.of(SimpleRecord.class))).isEqualTo(new SimpleRecord("value"));
        assertThat(codec.deserialize("null", new TypeRef<List<String>>() {
        })).isNull();
        assertThat(codec.deserialize("null", new TypeRef<Map<String, String>>() {
        })).isNull();
    }

    @Test
    void mapsSpecialWireNamesAndOptionalDiscoveryIdentityServer() {
        ServerDiscoveryInformation result = codec.deserialize(
                "{\"m.homeserver\":{\"base_url\":\"https://hs.example\"},"
                        + "\"m.identity_server\":{\"base_url\":\"https://is.example\"}}",
                ServerDiscoveryInformation.class);

        assertThat(result.homeServer().baseUrl()).isEqualTo(URI.create("https://hs.example"));
        assertThat(result.identityServer().baseUrl()).isEqualTo(URI.create("https://is.example"));
    }

    @Test
    void supportsModelSpecificWirePropertyNames() {
        SetReadMarkersRequest request = new SetReadMarkersRequest(
                new io.github.fherbreteau.matrix_client.model.EventId("$f"), null, null);

        assertThat(codec.serialize(request))
                .isEqualTo("{\"m.fully_read\":\"$f\",\"m.read\":null,\"m.read.private\":null}");
        assertThat(codec.deserialize("{\"m.fully_read\":\"$f\"}", SetReadMarkersRequest.class)).isEqualTo(
                new SetReadMarkersRequest(new io.github.fherbreteau.matrix_client.model.EventId("$f"), null, null));
    }

    @Test
    void serializesEnumsArraysNullsAndStringEscapes() {
        assertThat(codec.serialize(io.github.fherbreteau.matrix_client.model.Membership.JOIN)).isEqualTo("\"join\"");
        assertThat(codec.serialize(io.github.fherbreteau.matrix_client.model.room.Direction.FORWARD))
                .isEqualTo("\"f\"");
        assertThat(codec.deserialize("\"join\"", io.github.fherbreteau.matrix_client.model.Membership.class))
                .isEqualTo(io.github.fherbreteau.matrix_client.model.Membership.JOIN);
        assertThat(codec.deserialize("\"f\"", io.github.fherbreteau.matrix_client.model.room.Direction.class))
                .isEqualTo(io.github.fherbreteau.matrix_client.model.room.Direction.FORWARD);
        assertThat(codec.serialize(new String[] { "a", "b" })).isEqualTo("[\"a\",\"b\"]");
        assertThat(codec.serialize(null)).isEqualTo("null");
        assertThat(codec.serialize("a\\n\"b")).isEqualTo("\"a\\\\n\\\"b\"");
    }

    @Test
    void handlesExtraPropertyCollisionsAndRejectsNonStringJsonKeys() {
        RecordFixture collision = new RecordFixture("room", Map.of("display_name", "other"));
        assertThat(codec.serialize(collision)).isEqualTo("{\"display_name\":\"other\"}");
        Map<Object, Object> notStringKey = Map.of(1, "not a string key");
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(notStringKey));
    }

    @Test
    void serializesNumberShapesAndRejectsOutOfRangeValues() {
        assertThat(codec.serialize(Map.of("n", Integer.valueOf(5)))).isEqualTo("{\"n\":5}");
        assertThat(codec.serialize(Map.of("n", Long.valueOf(-5)))).isEqualTo("{\"n\":-5}");
        assertThat(codec.serialize(Map.of("n", new BigDecimal("5.0")))).isEqualTo("{\"n\":5}");
        assertThat(codec.serialize(Map.of("n", new BigDecimal("1.25")))).isEqualTo("{\"n\":1.25}");
        Map<String, Object> bigIntMap = Map.of("n", BigInteger.valueOf(9007199254740992L));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(bigIntMap, JsonSerializationMode.CANONICAL_JSON));
        Map<String, Object> bigNanMap = Map.of("n", Double.NaN);
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(bigNanMap));
    }

    @Test
    void appliesStrictModeOnlyWhenRequested() {
        Map<String, Object> payload = Map.of("fraction", 1.5);
        assertThat(codec.serialize(payload)).isEqualTo("{\"fraction\":1.5}");
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(payload, JsonSerializationMode.CANONICAL_JSON));
        assertThat(codec.serialize(Map.of("integer", 1), JsonSerializationMode.CANONICAL_JSON))
                .isEqualTo("{\"integer\":1}");
    }

    @Test
    void rejectsInvalidIdentifiersAndEnumValues() {
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"invalid\"", UserId.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"unknown\"", Membership.class));
    }

    @Test
    void registersAsAJsonCodecProvider() {
        assertThat(ServiceLoader.load(JsonCodec.class).stream().map(ServiceLoader.Provider::get)
                .anyMatch(Jackson2JsonCodec.class::isInstance)).isTrue();
    }
}
