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

public class EventRegistrationTest {

    @Test
    void eventTypesAreRegisteredThroughTestServiceProvider() {
        EventRegister register = EventRegistrar.getInstance();
        new TextMessage("hello", null, null, null, null, null, Map.of());
        new MegolmV1Encrypted("ciphertext", null, null, null, "session", Map.of());
        new SasV1VerificationStart(new io.github.fherbreteau.matrix_client.model.DeviceId("device"),
                java.util.List.of(), java.util.List.of(), null, java.util.List.of(), java.util.List.of(), null,
                Map.of());
        new UnknownVerificationStart(new io.github.fherbreteau.matrix_client.model.DeviceId("device"), null, "custom",
                null, null, Map.of());
        new io.github.fherbreteau.matrix_client.model.events.state.room.Member(null, null, null, null,
                io.github.fherbreteau.matrix_client.model.Membership.JOIN, null, null, Map.of());

        assertThat(TestEventRegister.events).containsEntry("m.room.member",
                io.github.fherbreteau.matrix_client.model.events.state.room.Member.class);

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
        assertThatIllegalArgumentException().isThrownBy(() -> new SasV1VerificationStart(
                new io.github.fherbreteau.matrix_client.model.DeviceId("device"), java.util.List.of(),
                java.util.List.of(), null, java.util.List.of(), "m.custom", java.util.List.of(), null, Map.of()));

        TextMessage text = new TextMessage("hello", null, null, null, null, null, Map.of());
        assertThat(text.msgtype()).isEqualTo(TextMessage.MSGTYPE);
        assertThat(text.body()).isEqualTo("hello");
    }

    public static final class TestEventRegister implements EventRegister {

        static final Map<String, Class<? extends EventContent>> events = new HashMap<>();
        static final Map<String, Class<? extends RoomMessage>> messages = new HashMap<>();
        static final Map<String, Class<? extends Encrypted>> encrypted = new HashMap<>();
        static final Map<String, Class<? extends io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart>> verification = new HashMap<>();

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
                Class<? extends io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart> verificationClass) {
            verification.put(type + ":" + (verificationType == null ? "<fallback>" : verificationType),
                    verificationClass);
        }
    }
}
