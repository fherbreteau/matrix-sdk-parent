package io.github.fherbreteau.matrix_client.core.util;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;

public class DummyJsonCodec implements JsonCodec {
    @Override
    public <T> T deserialize(String json, Class<T> type) {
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