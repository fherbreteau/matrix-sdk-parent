package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.WARNING;

import java.util.HashMap;
import java.util.Map;
import java.util.ServiceLoader;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventMapper;
import io.github.fherbreteau.matrix_client.model.events.EventRegister;
import io.github.fherbreteau.matrix_client.model.events.EventTypeProvider;
import io.github.fherbreteau.matrix_client.model.events.SdkEventTypeProvider;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.e2ee.SecretStorageKeyDescription;
import io.github.fherbreteau.matrix_client.model.events.e2ee.Encrypted;
import io.github.fherbreteau.matrix_client.model.events.e2ee.UnknownEncrypted;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.message.UnknownRoomMessage;
import io.github.fherbreteau.matrix_client.model.events.verification.UnknownVerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart;

public class EventMapperImpl implements EventMapper, EventRegister {

    private static final System.Logger LOGGER = System.getLogger(EventMapperImpl.class.getName());

    private final Map<String, Class<? extends EventContent>> typeToEventMap = new HashMap<>();

    private final Map<String, Class<? extends RoomMessage>> typeToMessageMap = new HashMap<>();

    private final Map<String, Class<? extends Encrypted>> typeToEncryptedtMap = new HashMap<>();

    private final Map<String, Class<? extends VerificationStart>> typeToVerificationtMap = new HashMap<>();

    private final RawEventContentConverter converter = new RawEventContentConverter();

    EventMapperImpl() {
        this(true);
    }

    EventMapperImpl(boolean registerSdkMappings) {
        this(registerSdkMappings, Thread.currentThread().getContextClassLoader());
    }

    EventMapperImpl(boolean registerSdkMappings, ClassLoader classLoader) {
        if (registerSdkMappings) {
            SdkEventTypeProvider.registerMappings(this);
        }
        ServiceLoader.load(EventTypeProvider.class, classLoader).stream().map(ServiceLoader.Provider::get)
                .filter(provider -> !(provider instanceof SdkEventTypeProvider))
                .forEach(provider -> provider.register(this));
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
        if (typeToMessageMap.containsKey(key(type, messageType))) {
            throw new MatrixException("SDK_EVENT_REGISTER", "Message type '" + type + "' is already registered");
        }
        typeToMessageMap.put(key(type, messageType), messageClass);
    }

    @Override
    public void registerEncrypted(String type, String encryptedType, Class<? extends Encrypted> encryptedClass) {
        if (!typeToEventMap.containsKey(type)) {
            registerEvent(type, Encrypted.class);
        }
        if (typeToEncryptedtMap.containsKey(key(type, encryptedType))) {
            throw new MatrixException("SDK_EVENT_REGISTER", "Encrypted type '" + type + "' is already registered");
        }
        typeToEncryptedtMap.put(key(type, encryptedType), encryptedClass);
    }

    @Override
    public void registerVerification(String type, String verificationType,
            Class<? extends VerificationStart> verificationClass) {
        if (!typeToEventMap.containsKey(type)) {
            registerEvent(type, VerificationStart.class);
        }
        if (typeToVerificationtMap.containsKey(key(type, verificationType))) {
            throw new MatrixException("SDK_EVENT_REGISTER", "Verification type '" + type + "' is already registered");
        }
        typeToVerificationtMap.put(key(type, verificationType), verificationClass);
    }

    private static String key(String type, String discriminator) {
        return type + "\u0000" + discriminator;
    }

    @Override
    public EventContent map(String type, Map<String, Object> content) {
        if (type.startsWith(SecretStorageKeyDescription.TYPE_PREFIX)) {
            try {
                SecretStorageKeyDescription description = converter.convert(content, SecretStorageKeyDescription.class);
                return new PrefixedEventContent(type, description);
            } catch (RuntimeException exception) {
                return unknown(type, content, exception);
            }
        }
        Class<? extends EventContent> eventType = typeToEventMap.get(type);
        if (eventType == null) {
            UnknownValues.log("event type", type);
            return new UnknownEventContent(type, content);
        }
        if (RoomMessage.class.equals(eventType)) {
            String subtype = discriminator(content, "msgtype");
            eventType = typeToMessageMap.getOrDefault(key(type, subtype),
                    typeToMessageMap.getOrDefault(key(type, null), UnknownRoomMessage.class));
            if (UnknownRoomMessage.class.equals(eventType)) {
                UnknownValues.log("message type", subtype);
            }
        } else if (Encrypted.class.equals(eventType)) {
            String subtype = discriminator(content, "algorithm");
            eventType = typeToEncryptedtMap.getOrDefault(key(type, subtype),
                    typeToEncryptedtMap.getOrDefault(key(type, null), UnknownEncrypted.class));
            if (UnknownEncrypted.class.equals(eventType)) {
                UnknownValues.log("encryption algorithm", subtype);
            }
        } else if (VerificationStart.class.equals(eventType)) {
            String subtype = discriminator(content, "method");
            eventType = typeToVerificationtMap.getOrDefault(key(type, subtype),
                    typeToVerificationtMap.getOrDefault(key(type, null), UnknownVerificationStart.class));
            if (UnknownVerificationStart.class.equals(eventType)) {
                UnknownValues.log("verification method", subtype);
            }
        }
        return convert(type, content, eventType);
    }

    private static String discriminator(Map<String, Object> content, String name) {
        Object value = content.get(name);
        return value instanceof String string ? string : null;
    }

    private EventContent convert(String type, Map<String, Object> content, Class<? extends EventContent> target) {
        try {
            return converter.convert(content, target);
        } catch (RuntimeException exception) {
            return unknown(type, content, exception);
        }
    }

    private EventContent unknown(String type, Map<String, Object> content, RuntimeException exception) {
        if (!content.isEmpty()) {
            LOGGER.log(WARNING, "Could not map event content for type '" + type + "': " + exception.getMessage());
        }
        return new UnknownEventContent(type, content);
    }

    /**
     * Returns an unmodifiable view of the registry for inspection.
     *
     * @return the registered event types
     */
    Map<String, Class<? extends EventContent>> registeredEventTypes() {
        return java.util.Collections.unmodifiableMap(typeToEventMap);
    }
}
