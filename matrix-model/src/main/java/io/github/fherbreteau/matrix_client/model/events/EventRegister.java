package io.github.fherbreteau.matrix_client.model.events;

import java.util.ServiceLoader;

import io.github.fherbreteau.matrix_client.model.events.e2ee.Encrypted;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart;

/**
 * Defines the SDK registry for mapping Matrix event types and content discriminators to Java classes.
 * <p>
 * This is an SDK extension point, not a Matrix protocol object or operation. Implementations may be supplied through
 * {@link ServiceLoader} and are used by the SDK's event-mapping facilities.
 */
public interface EventRegister {

    /**
     * Associates an event type with the class used to decode its content.
     *
     * @param type       the Matrix event type used as the lookup key
     * @param eventClass the content class to use for that event type
     * @throws RuntimeException if the registration is invalid or the event type is already registered
     */
    void registerEvent(String type, Class<? extends EventContent> eventClass);

    /**
     * Associates a room-message event type and message-type discriminator with a content class.
     *
     * @param type         the Matrix event type used as the lookup key
     * @param messageType  the discriminator value used to select the class, or {@code null} to register the fallback
     *                         for unrecognized message types
     * @param messageClass the class used to decode the message content
     * @throws RuntimeException if the registration is invalid or the event type and message type are already registered
     */
    void registerMessage(String type, String messageType, Class<? extends RoomMessage> messageClass);

    /**
     * Registers a room-message discriminator for {@code m.room.message}.
     *
     * @param messageType  the discriminator value used to select the class, or {@code null} to register the fallback
     *                         for unrecognized message types
     * @param messageClass the class used to decode the message content
     * @throws RuntimeException if the registration is invalid or the event type and message type are already registered
     */
    default void registerMessage(String messageType, Class<? extends RoomMessage> messageClass) {
        registerMessage("m.room.message", messageType, messageClass);
    }

    /**
     * Associates an encrypted-event type and encryption-algorithm discriminator with a content class.
     *
     * @param type           the Matrix event type used as the lookup key
     * @param encryptedType  the algorithm discriminator used to select the class, or {@code null} to register the
     *                           fallback for unrecognized algorithms
     * @param encryptedClass the class used to decode the encrypted content
     * @throws RuntimeException if the registration is invalid or the event type and algorithm are already registered
     */
    void registerEncrypted(String type, String encryptedType, Class<? extends Encrypted> encryptedClass);

    /**
     * Registers an encryption algorithm for {@code m.room.encrypted}.
     *
     * @param encryptedType  the algorithm discriminator used to select the class, or {@code null} to register the
     *                           fallback for unrecognized algorithms
     * @param encryptedClass the class used to decode the encrypted content
     * @throws RuntimeException if the registration is invalid or the event type and algorithm are already registered
     */
    default void registerEncrypted(String encryptedType, Class<? extends Encrypted> encryptedClass) {
        registerEncrypted("m.room.encrypted", encryptedType, encryptedClass);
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
    void registerVerification(String type, String verificationType,
            Class<? extends VerificationStart> verificationClass);

    /**
     * Registers a method for {@code m.key.verification.start}.
     *
     * @param verificationType  the method discriminator used to select the class, or {@code null} to register the
     *                              fallback for unrecognized methods
     * @param verificationClass the class used to decode the verification-start content
     * @throws RuntimeException if the registration is invalid or the event type and method are already registered
     */
    default void registerVerification(String verificationType, Class<? extends VerificationStart> verificationClass) {
        registerVerification("m.key.verification.start", verificationType, verificationClass);
    }
}
