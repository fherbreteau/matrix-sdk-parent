package io.github.fherbreteau.matrix_client.model.events;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.fherbreteau.matrix_client.model.events.e2ee.Encrypted;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart;

final class DefaultEventRegister implements EventRegister {

    private final Map<String, Class<? extends EventContent>> events = new ConcurrentHashMap<>();
    private final Map<String, Class<? extends RoomMessage>> messages = new ConcurrentHashMap<>();
    private final Map<String, Class<? extends Encrypted>> encrypted = new ConcurrentHashMap<>();
    private final Map<String, Class<? extends VerificationStart>> verification = new ConcurrentHashMap<>();

    @Override
    public void registerEvent(String type, Class<? extends EventContent> eventClass) {
        events.put(type, eventClass);
    }

    @Override
    public void registerMessage(String type, String messageType, Class<? extends RoomMessage> messageClass) {
        messages.put(type + ":" + messageType, messageClass);
    }

    @Override
    public void registerEncrypted(String type, String encryptedType, Class<? extends Encrypted> encryptedClass) {
        encrypted.put(type + ":" + encryptedType, encryptedClass);
    }

    @Override
    public void registerVerification(String type, String verificationType,
            Class<? extends VerificationStart> verificationClass) {
        verification.put(type + ":" + verificationType, verificationClass);
    }
}
