package io.github.fherbreteau.matrix_client.core.codec;

import java.nio.charset.StandardCharsets;

import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;

/**
 * Defines the SDK abstraction for converting between JSON text and Java values.
 *
 * <p>
 * This SPI has no direct Matrix specification counterpart; the JSON format of individual payloads is defined by their
 * respective Matrix endpoints and data models.
 *
 * <p>
 * Implementations must be thread-safe: one instance is used concurrently by all the requests of a client, and by all
 * the clients of an application service.
 */
public interface JsonCodec {

    /**
     * Decodes JSON text into a value of the requested type.
     *
     * @param json JSON text to decode
     * @param type target class
     * @param <T>  target value type
     * @return decoded value, or {@code null} if the JSON represents {@code null}
     * @throws CodecMatrixException with code {@code SDK_BAD_RESPONSE} if the JSON is malformed or cannot be mapped to
     *                                  the target type; the original failure is preserved as the cause and the message
     *                                  never includes the payload content
     */
    <T> T deserialize(String json, Class<T> type);

    /**
     * Decodes UTF-8 JSON bytes into a value of the requested type.
     *
     * @param json UTF-8 JSON bytes to decode
     * @param type target class
     * @param <T>  target value type
     * @return decoded value, or {@code null} if the JSON represents {@code null}
     * @throws CodecMatrixException with code {@code SDK_BAD_RESPONSE} if the JSON is malformed or cannot be mapped to
     *                                  the target type
     */
    default <T> T deserialize(byte[] json, Class<T> type) {
        return deserialize(new String(json, StandardCharsets.UTF_8), type);
    }

    /**
     * Decodes UTF-8 JSON bytes into a value of the requested parameterized type.
     *
     * @param json UTF-8 JSON bytes to decode
     * @param type target type, including generic arguments
     * @param <T>  target value type
     * @return decoded value, or {@code null} if the JSON represents {@code null}
     * @throws CodecMatrixException          with code {@code SDK_BAD_RESPONSE} if the JSON is malformed or cannot be
     *                                           mapped to the target type
     * @throws UnsupportedOperationException if this codec does not support parameterized target types
     */
    default <T> T deserialize(byte[] json, TypeRef<T> type) {
        return deserialize(new String(json, StandardCharsets.UTF_8), type);
    }

    /**
     * Decodes JSON text into a value of the requested parameterized type.
     *
     * @param json JSON text to decode
     * @param type target type, including generic arguments
     * @param <T>  target value type
     * @return decoded value, or {@code null} if the JSON represents {@code null}
     * @throws CodecMatrixException          with code {@code SDK_BAD_RESPONSE} if the JSON is malformed or cannot be
     *                                           mapped to the target type
     * @throws UnsupportedOperationException if this codec does not support parameterized target types
     */
    default <T> T deserialize(String json, TypeRef<T> type) {
        if (type.type() instanceof Class<?> rawType) {
            @SuppressWarnings("unchecked")
            Class<T> targetType = (Class<T>) rawType;
            return deserialize(json, targetType);
        }
        throw new UnsupportedOperationException("This JsonCodec does not support parameterized target types");
    }

    /**
     * Encodes a Java value as JSON text.
     *
     * @param value value to encode
     * @param <T>   value type
     * @return JSON text representing the value
     * @throws CodecMatrixException with code {@code M_BAD_JSON} if the value cannot be represented as JSON; the
     *                                  original failure is preserved as the cause and the message never includes the
     *                                  payload content
     */
    <T> String serialize(T value);

    /**
     * Encodes a Java value as UTF-8 JSON bytes.
     *
     * @param value value to encode
     * @param <T>   value type
     * @return UTF-8 bytes representing the value
     * @throws CodecMatrixException with code {@code M_BAD_JSON} if the value cannot be represented as JSON
     */
    default <T> byte[] serializeToBytes(T value) {
        return serialize(value).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Serializes a value using the requested validation mode as UTF-8 bytes.
     *
     * @param value value to encode
     * @param mode  serialization mode
     * @param <T>   value type
     * @return UTF-8 bytes representing the value
     * @throws CodecMatrixException          with code {@code M_BAD_JSON} if the value cannot be represented as JSON
     * @throws UnsupportedOperationException if strict mode is not implemented by this provider
     */
    default <T> byte[] serializeToBytes(T value, JsonSerializationMode mode) {
        return serialize(value, mode).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Serializes a value using the requested validation mode. Existing providers retain their request-mode behavior;
     * strict mode fails unless the provider explicitly supports its Canonical JSON value validation.
     *
     * @param value value to encode
     * @param mode  serialization mode
     * @param <T>   value type
     * @return compact JSON text (a Java string, encoded as UTF-8 by the transport)
     * @throws CodecMatrixException          with code {@code M_BAD_JSON} if the value cannot be represented as JSON
     * @throws UnsupportedOperationException if strict mode is not implemented by this provider
     */
    default <T> String serialize(T value, JsonSerializationMode mode) {
        if (mode == JsonSerializationMode.REQUEST) {
            return serialize(value);
        }
        throw new UnsupportedOperationException("This JsonCodec does not support strict Canonical JSON serialization");
    }
}