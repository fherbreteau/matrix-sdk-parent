package io.github.fherbreteau.matrix_client.model.events;

import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;

import io.github.fherbreteau.matrix_client.model.events.e2ee.Encrypted;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart;

/**
 * Provides access to the SDK event registry discovered through {@link ServiceLoader}.
 * <p>
 * This utility delegates to exactly one {@link EventRegister} provider and is an SDK abstraction, not a Matrix protocol
 * object. The provider is discovered when this class is initialized.
 */
public class EventRegistrar implements EventRegister {

    private static final EventRegistrar INSTANCE = new EventRegistrar(loadEventRegister());

    private static EventRegister loadEventRegister() {
        ServiceLoader<EventRegister> loader = ServiceLoader.load(EventRegister.class);
        List<EventRegister> registers = loader.stream().map(provider -> provider.get()).toList();
        return registers.isEmpty() ? new DefaultEventRegister() : registers.getFirst();
    }

    private final EventRegister eventRegister;

    private EventRegistrar(EventRegister register) {
        this.eventRegister = register;
    }

    /**
     * Provides the shared registry backed by the discovered {@link EventRegister} provider.
     *
     * @return the shared event registry
     * @throws ExceptionInInitializerError if no provider is available or multiple providers are discovered
     * @throws ServiceConfigurationError   if a provider cannot be loaded
     */
    public static EventRegister getInstance() {
        return INSTANCE;
    }

    /**
     * Associates an event type with the class used to decode its content.
     *
     * @param type       the Matrix event type used as the lookup key
     * @param eventClass the content class to use for that event type
     * @throws RuntimeException if the registration is invalid or the event type is already registered
     */
    @Override
    public void registerEvent(String type, Class<? extends EventContent> eventClass) {
        eventRegister.registerEvent(type, eventClass);
    }

    /**
     * Associates a room-message event type and message-type discriminator with a content class.
     *
     * @param type         the Matrix event type containing the message
     * @param messageType  the discriminator value used to select the class, or {@code null} to register the fallback
     *                         for unrecognized message types
     * @param messageClass the class used to decode the message content
     * @throws RuntimeException if the registration is invalid or the event type and message type are already registered
     */
    @Override
    public void registerMessage(String type, String messageType, Class<? extends RoomMessage> messageClass) {
        eventRegister.registerMessage(type, messageType, messageClass);
    }

    @Override
    public void registerMessage(String messageType, Class<? extends RoomMessage> messageClass) {
        eventRegister.registerMessage(messageType, messageClass);
    }

    /**
     * Associates an encrypted-event type and encryption-algorithm discriminator with a content class.
     *
     * @param type           the Matrix event type containing the encrypted content
     * @param encryptedType  the algorithm discriminator used to select the class, or {@code null} to register the
     *                           fallback for unrecognized algorithms
     * @param encryptedClass the class used to decode the encrypted content
     * @throws RuntimeException if the registration is invalid or the event type and algorithm are already registered
     */
    @Override
    public void registerEncrypted(String type, String encryptedType, Class<? extends Encrypted> encryptedClass) {
        eventRegister.registerEncrypted(type, encryptedType, encryptedClass);
    }

    @Override
    public void registerEncrypted(String encryptedType, Class<? extends Encrypted> encryptedClass) {
        eventRegister.registerEncrypted(encryptedType, encryptedClass);
    }

    /**
     * Associates a verification-start event type and verification-method discriminator with a content class.
     *
     * @param type              the Matrix event type containing the verification-start content
     * @param verificationType  the method discriminator used to select the class, or {@code null} to register the
     *                              fallback for unrecognized methods
     * @param verificationClass the class used to decode the verification-start content
     * @throws RuntimeException if the registration is invalid or the event type and method are already registered
     */
    @Override
    public void registerVerification(String type, String verificationType,
            Class<? extends VerificationStart> verificationClass) {
        eventRegister.registerVerification(type, verificationType, verificationClass);
    }

    @Override
    public void registerVerification(String verificationType, Class<? extends VerificationStart> verificationClass) {
        eventRegister.registerVerification(verificationType, verificationClass);
    }
}
