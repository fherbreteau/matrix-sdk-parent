package io.github.fherbreteau.matrix_client.model.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.events.e2ee.Encrypted;
import io.github.fherbreteau.matrix_client.model.events.e2ee.MegolmV1Encrypted;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.verification.SasV1VerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.UnknownVerificationStart;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.events.state.room.Member;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart;
import io.github.fherbreteau.matrix_client.model.events.SdkEventTypeProvider;
import io.github.fherbreteau.matrix_client.model.events.EventTypeProvider;
import io.github.fherbreteau.matrix_client.model.events.BasicEvent;
import io.github.fherbreteau.matrix_client.model.events.EventMapper;
import java.util.List;

public class EventRegistrationTest {

    @Test
    void eventTypesAreRegisteredThroughTestServiceProvider() {
        EventRegister register = EventRegistrar.getInstance();
        new TextMessage("hello", null, null, null, null, null, Map.of());
        new MegolmV1Encrypted("ciphertext", null, null, null, "session", Map.of());
        new SasV1VerificationStart(new DeviceId("device"), List.of(), List.of(), null, List.of(), List.of(), null,
                Map.of());
        new UnknownVerificationStart(new DeviceId("device"), null, "custom", null, null, Map.of());
        new Member(null, null, null, null, Membership.JOIN, null, null, Map.of());

        assertThat(TestEventRegister.events).containsEntry("m.room.member", Member.class);

        assertThat(register).isInstanceOf(EventRegistrar.class);
        assertThat(TestEventRegister.messages).containsEntry(TextMessage.TYPE + ":" + TextMessage.MSGTYPE,
                TextMessage.class);
        assertThat(TestEventRegister.encrypted).containsEntry(Encrypted.TYPE + ":" + MegolmV1Encrypted.ALGORITHM_NAME,
                MegolmV1Encrypted.class);
        assertThat(TestEventRegister.verification)
                .containsEntry(SasV1VerificationStart.TYPE + ":" + SasV1VerificationStart.METHOD_NAME,
                        SasV1VerificationStart.class)
                .containsEntry(SasV1VerificationStart.TYPE + ":<fallback>", UnknownVerificationStart.class);
    }

    @Test
    void eventTypesExposeTheirRegisteredProtocolNames() {
        assertThat(new TextMessage("hello", null, null, null, null, null, Map.of()).eventType())
                .isEqualTo(RoomMessage.TYPE);
        assertThat(new UnknownEventContent("com.example.custom", Map.of()).eventType()).isEqualTo("com.example.custom");
    }

    @Test
    void discriminatedModelsValidateTheirFixedTypeAndRequiredData() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TextMessage("hello", null, null, null, null, null, "m.custom", Map.of()));
        assertThatIllegalArgumentException().isThrownBy(
                () -> new MegolmV1Encrypted("m.custom", "ciphertext", null, null, null, "session", Map.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new SasV1VerificationStart(new DeviceId("device"),
                List.of(), List.of(), null, List.of(), "m.custom", List.of(), null, Map.of()));

        TextMessage text = new TextMessage("hello", null, null, null, null, null, Map.of());
        assertThat(text.msgtype()).isEqualTo(TextMessage.MSGTYPE);
        assertThat(text.body()).isEqualTo("hello");
    }

    @Test
    void sdkEventTypeProviderRegistersAllBuiltInMappings() {
        TestEventRegister register = new TestEventRegister();
        new SdkEventTypeProvider().register(register);

        assertThat(register.events).containsKeys("m.room.message", "m.room.encrypted", "m.room.member",
                "m.room.power_levels", "m.secret_storage.default_key", "m.key.verification.start");
        assertThat(register.messages).containsKey("m.room.message:m.text");
        assertThat(register.messages).containsKey("m.room.message:<fallback>");
        assertThat(register.encrypted).containsKey("m.room.encrypted:m.megolm.v1.aes-sha2");
        assertThat(register.encrypted).containsKey("m.room.encrypted:<fallback>");
        assertThat(register.verification).containsKey("m.key.verification.start:m.sas.v1");
        assertThat(register.verification).containsKey("m.key.verification.start:<fallback>");
    }

    @Test
    void eventContentDefaultMethodConvertsThroughMapper() {
        EventMapper mapper = (type, content) -> new UnknownEventContent(type, content);
        BasicEvent event = new BasicEvent(Map.of("body", "hi"), "com.example.custom");

        EventContent converted = event.content(mapper);

        assertThat(converted).isInstanceOf(UnknownEventContent.class);
        assertThat(converted.eventType()).isEqualTo("com.example.custom");
    }

    @Test
    void eventRegistrarDelegatesAllRegisterMethods() {
        EventRegister register = EventRegistrar.getInstance();
        assertThat(register).isInstanceOf(EventRegistrar.class);

        // The default methods on EventRegister delegate to the 3-arg variants
        EventRegister capturing = new TestEventRegister();
        capturing.registerMessage("m.custom", TextMessage.class);
        capturing.registerEncrypted("m.custom", MegolmV1Encrypted.class);
        capturing.registerVerification("m.custom", UnknownVerificationStart.class);

        assertThat(TestEventRegister.messages).containsKey("m.room.message:m.text");
        assertThat(TestEventRegister.encrypted).containsKey("m.room.encrypted:m.megolm.v1.aes-sha2");
        assertThat(TestEventRegister.verification).containsKey("m.key.verification.start:m.sas.v1");
    }

    public static final class TestEventRegister implements EventRegister {

        static final Map<String, Class<? extends EventContent>> events = new HashMap<>();
        static final Map<String, Class<? extends RoomMessage>> messages = new HashMap<>();
        static final Map<String, Class<? extends Encrypted>> encrypted = new HashMap<>();
        static final Map<String, Class<? extends VerificationStart>> verification = new HashMap<>();

        @Override
        public void registerEvent(String type, Class<? extends EventContent> eventClass) {
            events.put(type, eventClass);
        }

        @Override
        public void registerMessage(String type, String messageType, Class<? extends RoomMessage> messageClass) {
            messages.put(type + ":" + (messageType == null ? "<fallback>" : messageType), messageClass);
        }

        @Override
        public void registerEncrypted(String type, String encryptedType, Class<? extends Encrypted> encryptedClass) {
            encrypted.put(type + ":" + (encryptedType == null ? "<fallback>" : encryptedType), encryptedClass);
        }

        @Override
        public void registerVerification(String type, String verificationType,
                Class<? extends VerificationStart> verificationClass) {
            verification.put(type + ":" + (verificationType == null ? "<fallback>" : verificationType),
                    verificationClass);
        }
    }
}
