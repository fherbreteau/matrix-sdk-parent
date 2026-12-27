package io.github.fherbreteau.matrix_client.core.util;

import java.util.List;
import java.util.Map;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

public class DummyJsonCodec implements JsonCodec {
    @Override
    public <T> T deserialize(String json, Class<T> type) {
        if (type == VersionsResponse.class) {
            return type.cast(new VersionsResponse(Map.of(), List.of("v1.10")));
        }
        return null;
    }

    @Override
    public <T> T deserialize(String json, TypeRef<T> type) {
        return null;
    }

    @Override
    public <T> String serialize(T value) {
        return "{}";
    }
}