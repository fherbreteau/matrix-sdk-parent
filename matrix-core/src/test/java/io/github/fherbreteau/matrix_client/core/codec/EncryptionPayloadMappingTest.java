package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.e2ee.Key;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;
import io.github.fherbreteau.matrix_client.model.e2ee.SignedKey;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;

class EncryptionPayloadMappingTest {

    private static final UserId ALICE = new UserId("@alice:example.org");
    private static final KeyId KEY_ID = new KeyId(KeyAlgorithm.ED25519, "DEVICE");
    private static final Map<String, Object> SIGNATURES = Map.of("@alice:example.org",
            Map.of("ed25519:DEVICE", "signature"));

    private static Object fromJson(Object value, Type type) {
        return ModelJsonMapper.fromJsonValue(value, type, (raw, target) -> raw);
    }

    private static <T> T decode(Object neutral, Class<T> type) {
        return new AbstractNeutralJsonCodec() {
            @Override
            protected Object parse(String json) {
                return neutral;
            }
        }.deserialize("{}".getBytes(StandardCharsets.UTF_8), type);
    }

    @Test
    void writesTypedMapKeysAsWireNames() {
        assertThat(ModelJsonMapper.toJsonValue(Map.of(ALICE, "user"))).isEqualTo(Map.of(ALICE.value(), "user"));
        assertThat(ModelJsonMapper.toJsonValue(Map.of(new DeviceId("DEVICE"), "device")))
                .isEqualTo(Map.of("DEVICE", "device"));
        assertThat(ModelJsonMapper.toJsonValue(Map.of(KEY_ID, "key"))).isEqualTo(Map.of("ed25519:DEVICE", "key"));
        assertThat(ModelJsonMapper.toJsonValue(Map.of(KeyAlgorithm.SIGNED_CURVE25519, 1)))
                .isEqualTo(Map.of("signed_curve25519", 1));
    }

    @Test
    void readsKeyIdentifierMapKeys() {
        Object decoded = fromJson(Map.of("ed25519:DEVICE", "key"), new TypeRef<Map<KeyId, String>>() {
        }.type());

        assertThat(decoded).isEqualTo(Map.of(KEY_ID, "key"));
    }

    @Test
    void writesUnsignedAndSignedKeys() {
        Map<UserId, Map<KeyId, String>> signatures = Map.of(ALICE, Map.of(KEY_ID, "signature"));

        assertThat(ModelJsonMapper.toJsonValue(new Key("unsigned"))).isEqualTo("unsigned");
        assertThat(ModelJsonMapper.toJsonValue(new SignedKey("signed", signatures)))
                .isEqualTo(Map.of("key", "signed", "signatures", SIGNATURES));
        assertThat(ModelJsonMapper.toJsonValue(new SignedKey("signed", signatures, false)))
                .isEqualTo(Map.of("key", "signed", "signatures", SIGNATURES, "fallback", false));
    }

    @Test
    void rejectsUnknownKeySubclasses() {
        Key custom = new Key("value") {
        };

        assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.toJsonValue(custom));
    }

    @Test
    void readsUnsignedAndSignedKeys() {
        Map<String, Object> signed = Map.of("key", "signed", "signatures", SIGNATURES, "fallback", true);
        SignedKey expected = new SignedKey("signed", Map.of(ALICE, Map.of(KEY_ID, "signature")), true);

        assertThat(decode("unsigned", Key.class)).isEqualTo(new Key("unsigned"));
        assertThat(decode(signed, Key.class)).isEqualTo(expected);
        assertThat(decode(signed, SignedKey.class)).isEqualTo(expected);
        assertThat(fromJson(List.of("unsigned", signed), new TypeRef<List<Key>>() {
        }.type())).isEqualTo(List.of(new Key("unsigned"), expected));
    }

    @Test
    void rejectsInvalidKeys() {
        Map<String, Object> nullSignatures = new LinkedHashMap<>();
        nullSignatures.put("key", "signed");
        nullSignatures.put("signatures", null);
        List<Object> invalid = List.of(1, Map.of("signatures", Map.of()), Map.of("key", "signed"), nullSignatures,
                Map.of("key", "signed", "signatures", Map.of(), "fallback", "yes"));

        for (Object value : invalid) {
            assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> decode(value, Key.class));
        }
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> decode("signed", SignedKey.class));
    }

    @Test
    void writesUnknownEventContentAsItsRawContent() {
        var content = new UnknownEventContent("org.example.custom", Map.of("value", 1));

        assertThat(ModelJsonMapper.toJsonValue(content)).isEqualTo(Map.of("value", 1));
    }
}
