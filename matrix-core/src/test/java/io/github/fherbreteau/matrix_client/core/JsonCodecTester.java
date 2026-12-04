package io.github.fherbreteau.matrix_client.core;

import java.util.HashMap;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;

public class JsonCodecTester implements JsonCodec {

    private final Map<String, Object> deserializationMap = new HashMap<>();
    private final Map<Class<?>, String> serializationMap = new HashMap<>();

    public void registerSerialization(Class<?> type, String result) {
        serializationMap.put(type, result);
    }

    public void registerDeserialization(String response, Object result) {
        deserializationMap.put(response, result);
    }

    public void reset() {
        deserializationMap.clear();
        serializationMap.clear();
    }

    @Override
    public <T> T deserialize(String json, Class<T> type) {
        Object result = deserializationMap.get(json);
        return type.cast(result);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T deserialize(String json, io.github.fherbreteau.matrix_client.core.codec.TypeRef<T> type) {
        Object result = deserializationMap.get(json);
        return (T) result;
    }

    @Override
    public <T> String serialize(T value) {
        return serializationMap.get(value.getClass());
    }

    @Override
    public <T> String serialize(T value, io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode mode) {
        String result = serialize(value);
        if (result == null && value != null) {
            result = serializationMap.entrySet().stream().filter(entry -> entry.getKey().isInstance(value))
                    .map(Map.Entry::getValue).findFirst().orElse(null);
        }
        return result;
    }
}
