package io.github.fherbreteau.matrix_client.core.codec;

public interface JsonCodec {

    <T> T deserialize(String json, Class<T> type);

    <T> String serialize(T value);
}