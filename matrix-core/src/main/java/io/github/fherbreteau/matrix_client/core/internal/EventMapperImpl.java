package io.github.fherbreteau.matrix_client.core.internal;

import java.util.HashMap;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventMapper;
import io.github.fherbreteau.matrix_client.model.events.EventRegister;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.e2ee.Encrypted;
import io.github.fherbreteau.matrix_client.model.events.e2ee.UnknownEncrypted;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.message.UnknownRoomMessage;
import io.github.fherbreteau.matrix_client.model.events.verification.UnknownVerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart;

public class EventMapperImpl implements EventMapper, EventRegister {

    private final JsonCodec codec;

    private final Map<String, Class<? extends EventContent>> typeToEventMap = new HashMap<>();

    private final Map<String, Class<? extends RoomMessage>> typeToMessageMap = new HashMap<>();

    private final Map<String, Class<? extends Encrypted>> typeToEncryptedtMap = new HashMap<>();

    private final Map<String, Class<? extends VerificationStart>> typeToVerificationtMap = new HashMap<>();

    EventMapperImpl(JsonCodec codec) {
        this.codec = codec;
    }

    @Override
    public void registerEvent(String type, Class<? extends EventContent> eventClass) {
        if (typeToEventMap.containsKey(type)) {
            throw new MatrixException("SDK_EVENT_REGISTER", "Event type '" + type + "' is already registered");
        }
        typeToEventMap.put(type, eventClass);
    }

    @Override
    public void registerMessage(String type, String messageType, Class<? extends RoomMessage> messageClass) {
        if (!typeToEventMap.containsKey(type)) {
            registerEvent(type, RoomMessage.class);
        }
        if (typeToMessageMap.containsKey(messageType)) {
            throw new MatrixException("SDK_EVENT_REGISTER", "Message type '" + type + "' is already registered");
        }
        typeToMessageMap.put(messageType, messageClass);
    }

    @Override
    public void registerEncrypted(String type, String encryptedType, Class<? extends Encrypted> encryptedClass) {
        if (!typeToEventMap.containsKey(type)) {
            registerEvent(type, Encrypted.class);
        }
        if (typeToEncryptedtMap.containsKey(encryptedType)) {
            throw new MatrixException("SDK_EVENT_REGISTER", "Encrypted type '" + type + "' is already registered");
        }
        typeToEncryptedtMap.put(encryptedType, encryptedClass);
    }

    @Override
    public void registerVerification(String type, String verificationType,
            Class<? extends VerificationStart> verificationClass) {
        if (!typeToEventMap.containsKey(type)) {
            registerEvent(type, VerificationStart.class);
        }
        if (typeToVerificationtMap.containsKey(verificationType)) {
            throw new MatrixException("SDK_EVENT_REGISTER", "Verification type '" + type + "' is already registered");
        }
        typeToVerificationtMap.put(verificationType, verificationClass);
    }

    @Override
    public EventContent map(String type, Map<String, Object> content) {
        Class<? extends EventContent> eventType = typeToEventMap.getOrDefault(type, UnknownEventContent.class);
        if (RoomMessage.class.equals(eventType)) {
            String subType = (String) content.get("msgtype");
            eventType = typeToMessageMap.getOrDefault(subType, UnknownRoomMessage.class);
        } else if (Encrypted.class.equals(eventType)) {
            String subType = (String) content.get("algorithm");
            eventType = typeToEncryptedtMap.getOrDefault(subType, UnknownEncrypted.class);
        } else if (VerificationStart.class.equals(eventType)) {
            String subtype = (String) content.get("method");
            eventType = typeToVerificationtMap.getOrDefault(subtype, UnknownVerificationStart.class);
        }

        String body = codec.serialize(content, JsonSerializationMode.CANONICAL_JSON);

        return codec.deserialize(body, eventType);
    }
}
