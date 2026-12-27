package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.util.CustomizedClassLoader;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationMac;
import io.github.fherbreteau.matrix_client.model.events.EventRegister;
import io.github.fherbreteau.matrix_client.model.events.EventTypeProvider;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.e2ee.SecretStorageKeyDescription;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.state.room.Member;

class EventMapperImplTest {

    private final EventMapperImpl mapper = new EventMapperImpl();

    @Test
    void returnsRawContentForUnregisteredEventType() {
        Map<String, Object> content = Map.of("value", 1);

        EventContent result = mapper.map("com.example.unknown", content);

        assertThat(result).isEqualTo(new UnknownEventContent("com.example.unknown", content));
    }

    @Test
    void unknownContentRecursivelyFreezesNestedJsonValues() {
        LinkedHashMap<String, Object> nested = new LinkedHashMap<>();
        nested.put("nullable", null);
        nested.put("items", new ArrayList<>(Arrays.asList("first", null)));
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("nested", nested);

        UnknownEventContent result = (UnknownEventContent) mapper.map("com.example.unknown", content);
        nested.put("late", "mutation");

        assertThat(result.content()).containsOnlyKeys("nested");
        Map<?, ?> frozenNested = (Map<?, ?>) result.content().get("nested");
        assertThat(frozenNested.get("nullable")).isNull();
        List<?> copiedItems = (List<?>) frozenNested.get("items");
        assertThat(copiedItems).hasSize(2);
        assertThat(copiedItems.get(0)).isEqualTo("first");
        assertThat(copiedItems.get(1)).isNull();
        assertThatThrownBy(frozenNested::clear).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void mapsSdkMessageDiscriminatorDirectlyFromMap() {
        Map<String, Object> content = Map.of("msgtype", "m.text", "body", "hello");

        assertThat(mapper.map("m.room.message", content))
                .isEqualTo(new TextMessage("hello", null, null, null, null, null, Map.of()));
    }

    @Test
    void returnsUnknownContentWhenKnownDiscriminatorConversionFails() {
        Map<String, Object> content = Map.of("msgtype", "m.text", "body", 42);

        assertThat(mapper.map("m.room.message", content)).isEqualTo(new UnknownEventContent("m.room.message", content));
    }

    @Test
    void resolvesDiscriminatorsWithinTheirEventType() {
        EventMapperImpl customMapper = new EventMapperImpl(false);
        Map<String, Object> content = Map.of("msgtype", "m.text", "body", "hello");
        customMapper.registerEvent("com.example.message", RoomMessage.class);
        customMapper.registerMessage("com.example.message", "m.text", TextMessage.class);

        assertThat(customMapper.map("com.example.message", content))
                .isEqualTo(new TextMessage("hello", null, null, null, null, null, Map.of()));
    }

    @Test
    void mapsSecretStorageKeyPrefixTypesToTheirDescription() {
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("algorithm", SecretStorageKeyDescription.AES_HMAC_SHA2);
        content.put("name", "my key");

        EventContent result = mapper.map("m.secret_storage.key.myKey", content);

        assertThat(result).isInstanceOf(PrefixedEventContent.class);
        PrefixedEventContent prefixed = (PrefixedEventContent) result;
        assertThat(prefixed.eventType()).isEqualTo("m.secret_storage.key.myKey");
        assertThat(prefixed.description().algorithm()).isEqualTo(SecretStorageKeyDescription.AES_HMAC_SHA2);
        assertThat(prefixed.description().name()).isEqualTo("my key");
    }

    @Test
    void returnsUnknownContentWhenSecretStorageKeyConversionFails() {
        Map<String, Object> content = Map.of("name", "no algorithm");

        EventContent result = mapper.map("m.secret_storage.key.bad", content);

        assertThat(result).isInstanceOf(UnknownEventContent.class);
        assertThat(((UnknownEventContent) result).type()).isEqualTo("m.secret_storage.key.bad");
    }

    @Test
    void rejectsDuplicateEventTypeRegistration() {
        EventMapperImpl customMapper = new EventMapperImpl(false);

        customMapper.registerEvent("com.example.custom", TextMessage.class);
        assertThatExceptionOfType(MatrixException.class)
                .isThrownBy(() -> customMapper.registerEvent("com.example.custom", TextMessage.class))
                .satisfies(exception -> assertThat(exception.getCode()).isEqualTo("SDK_EVENT_REGISTER"));
    }

    @Test
    void loadsEventTypeProvidersThroughServiceLoaderAndRejectsDuplicates() {
        CustomizedClassLoader classLoader = new CustomizedClassLoader();
        classLoader.registerServiceImplementations(EventTypeProvider.class, CustomEventTypeProvider.class);

        EventMapperImpl customMapper = new EventMapperImpl(false, classLoader);
        Map<String, Object> content = Map.of("msgtype", "m.text", "body", "hi");
        assertThat(customMapper.map("com.example.loaded", content))
                .isEqualTo(new TextMessage("hi", null, null, null, null, null, Map.of()));

        CustomizedClassLoader duplicateLoader = new CustomizedClassLoader();
        duplicateLoader.registerServiceImplementations(EventTypeProvider.class, CustomEventTypeProvider.class,
                DuplicateEventTypeProvider.class);
        MatrixException exception = catchThrowableOfType(MatrixException.class,
                () -> new EventMapperImpl(false, duplicateLoader));
        assertThat(exception).isNotNull();
        assertThat(exception.getCode()).isEqualTo("SDK_EVENT_REGISTER");
    }

    /** Contributes a unique custom event type for ServiceLoader tests. */
    public static final class CustomEventTypeProvider implements EventTypeProvider {
        @Override
        public void register(EventRegister register) {
            register.registerEvent("com.example.loaded", RoomMessage.class);
            register.registerMessage("com.example.loaded", "m.text", TextMessage.class);
        }
    }

    /** Contributes a duplicate of an SDK event type, which must be rejected. */
    public static final class DuplicateEventTypeProvider implements EventTypeProvider {
        @Override
        public void register(EventRegister register) {
            register.registerEvent("com.example.loaded", RoomMessage.class);
        }
    }

    @Test
    void emptyRedactedContentReturnsUnknownWithoutFailing() {
        EventContent result = mapper.map("m.room.message", Map.of());

        assertThat(result).isInstanceOf(UnknownEventContent.class);
        assertThat(((UnknownEventContent) result).type()).isEqualTo("m.room.message");
        assertThat(((UnknownEventContent) result).content()).isEmpty();
    }

    @Test
    void partiallyRetainedRedactedContentStillMapsWhenItFits() {
        Map<String, Object> content = Map.of("membership", "join");

        EventContent result = mapper.map("m.room.member", content);

        assertThat(result).isInstanceOf(Member.class);
        assertThat(((Member) result).membership()).isEqualTo(Membership.JOIN);
    }

    @Test
    void nonEmptyInvalidContentReturnsUnknownAndKeepsRawContent() {
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("msgtype", "m.text");
        content.put("body", 42);

        EventContent result = mapper.map("m.room.message", content);

        assertThat(result).isInstanceOf(UnknownEventContent.class);
        assertThat(((UnknownEventContent) result).content()).isEqualTo(content);
    }

    @Test
    void mapsKeyIdentifierMapKeys() {
        Map<String, Object> content = Map.of("keys", "keys-mac", "mac", Map.of("ed25519:DEVICE", "mac"),
                "transaction_id", "txn");

        EventContent result = mapper.map("m.key.verification.mac", content);

        assertThat(result).isInstanceOfSatisfying(VerificationMac.class, mac -> assertThat(mac.mac())
                .containsExactly(Map.entry(new KeyId(KeyAlgorithm.ED25519, "DEVICE"), "mac")));
    }
}
