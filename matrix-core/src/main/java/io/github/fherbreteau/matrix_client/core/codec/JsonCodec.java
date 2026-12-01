package io.github.fherbreteau.matrix_client.core.codec;

/**
 * Defines the SDK abstraction for converting between JSON text and Java values.
 *
 * <p>
 * This SPI has no direct Matrix specification counterpart; the JSON format of individual payloads is defined by their
 * respective Matrix endpoints and data models.
 */
public interface JsonCodec {

    /**
     * Decodes JSON text into a value of the requested type.
     *
     * @param json JSON text to decode
     * @param type target class
     * @param <T>  target value type
     * @return decoded value, or {@code null} if the JSON represents {@code null}
     * @throws RuntimeException if the JSON is invalid or cannot be mapped to the target type
     */
    <T> T deserialize(String json, Class<T> type);

    /**
     * Encodes a Java value as JSON text.
     *
     * @param value value to encode
     * @param <T>   value type
     * @return JSON text representing the value
     * @throws RuntimeException if the value cannot be represented as JSON
     */
    <T> String serialize(T value);
}