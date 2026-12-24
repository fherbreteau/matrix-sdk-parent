package io.github.fherbreteau.matrix_client.jsonb;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import io.github.fherbreteau.matrix_client.core.codec.AbstractNeutralJsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.ModelJsonMapper;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonString;
import jakarta.json.JsonValue;

/**
 * JSON-B implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class JsonbJsonCodec extends AbstractNeutralJsonCodec {

    /**
     * Creates a codec using the module's standard wire naming convention, for {@link java.util.ServiceLoader} use.
     */
    public JsonbJsonCodec() {
        // Nothing to initialize, the constructor only exists to be documented and used by ServiceLoader.
    }

    @Override
    protected Object parse(String json) {
        try (var reader = Json.createReader(new StringReader(json))) {
            return toNeutral(reader.readValue());
        }
    }

    private Object toNeutral(JsonValue node) {
        return ModelJsonMapper.toNeutralJsonValue(node, JSONB_TREE_ADAPTER);
    }

    private static final ModelJsonMapper.JsonTreeAdapter<JsonValue> JSONB_TREE_ADAPTER = ModelJsonMapper
            .jsonTreeAdapter(node -> node == null || node == JsonValue.NULL, JsonObject.class::isInstance,
                    JsonArray.class::isInstance, JsonString.class::isInstance,
                    node -> node == JsonValue.TRUE || node == JsonValue.FALSE,
                    node -> node instanceof JsonNumber number && number.isIntegral(),
                    node -> node instanceof JsonNumber number && !number.isIntegral(),
                    node -> ((JsonString) node).getString(),
                    node -> node == JsonValue.TRUE ? Boolean.TRUE : Boolean.FALSE,
                    node -> ((JsonNumber) node).bigIntegerValue(), node -> ((JsonNumber) node).bigDecimalValue(),
                    node -> ((JsonObject) node).entrySet(), JsonbJsonCodec::arrayElements);

    private static Iterable<JsonValue> arrayElements(JsonValue node) {
        List<JsonValue> values = new ArrayList<>(((JsonArray) node).size());
        ((JsonArray) node).forEach(values::add);
        return values;
    }
}
