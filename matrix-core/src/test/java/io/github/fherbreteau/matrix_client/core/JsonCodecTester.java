package io.github.fherbreteau.matrix_client.core;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

public class JsonCodecTester implements JsonCodec {

    /** Body decoded as a supported server version list, without registration. */
    public static final String SUPPORTED_VERSIONS = "supported-versions";

    private final Map<String, Object> deserializationMap = new HashMap<>();
    private final Map<Class<?>, String> serializationMap = new HashMap<>();
    private JsonSerializationMode lastSerializationMode;

    public void registerSerialization(Class<?> type, String result) {
        serializationMap.put(type, result);
    }

    public void registerDeserialization(String response, Object result) {
        deserializationMap.put(response, result);
    }

    public JsonSerializationMode lastSerializationMode() {
        return lastSerializationMode;
    }

    public void reset() {
        lastSerializationMode = null;
        deserializationMap.clear();
        serializationMap.clear();
    }

    @Override
    public <T> T deserialize(byte[] json, Class<T> type) {
        return deserialize(new String(json, StandardCharsets.UTF_8), type);
    }

    @Override
    public <T> T deserialize(byte[] json, TypeRef<T> type) {
        return deserialize(new String(json, StandardCharsets.UTF_8), type);
    }

    @Override
    public <T> T deserialize(String json, Class<T> type) {
        Object result = deserializationMap.get(json);
        if (result == null && SUPPORTED_VERSIONS.equals(json)) {
            result = new VersionsResponse(Map.of(), List.of("v1.10"));
        }
        return type.cast(result);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T deserialize(String json, TypeRef<T> type) {
        Object result = deserializationMap.get(json);
        return (T) result;
    }

    @Override
    public <T> byte[] serializeToBytes(T value) {
        return serialize(value).getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public <T> byte[] serializeToBytes(T value, JsonSerializationMode mode) {
        return serialize(value, mode).getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public <T> String serialize(T value) {
        return serializationMap.get(value.getClass());
    }

    @Override
    public <T> String serialize(T value, JsonSerializationMode mode) {
        lastSerializationMode = mode;
        String result = serialize(value);
        if (result == null && value != null) {
            result = serializationMap.entrySet().stream().filter(entry -> entry.getKey().isInstance(value))
                    .map(Map.Entry::getValue).findFirst().orElse(null);
        }
        return result;
    }
}
