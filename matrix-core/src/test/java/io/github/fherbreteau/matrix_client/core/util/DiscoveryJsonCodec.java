package io.github.fherbreteau.matrix_client.core.util;

import java.net.URI;
import java.util.Map;

import java.util.List;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;

public class DiscoveryJsonCodec implements JsonCodec {
    @Override
    public <T> T deserialize(String json, Class<T> type) {
        if (type == VersionsResponse.class) {
            return type.cast(new VersionsResponse(Map.of(), List.of("v1.10")));
        }
        if ("discovery".equals(json)) {
            return type.cast(new ServerDiscoveryInformation(
                    new ServerDiscoveryInformation.HomeServerInfo(URI.create("http://matrix.example")), null,
                    Map.of()));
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
