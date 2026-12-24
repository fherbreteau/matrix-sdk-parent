package io.github.fherbreteau.matrix_client.gson;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import io.github.fherbreteau.matrix_client.core.codec.AbstractNeutralJsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.ModelJsonMapper;

/**
 * Gson implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class GsonJsonCodec extends AbstractNeutralJsonCodec {

    private final Gson gson = new GsonBuilder().serializeNulls().create();

    /**
     * Creates a codec with the module's default Gson configuration, for {@link java.util.ServiceLoader} use.
     */
    public GsonJsonCodec() {
        // Nothing to initialize, the constructor only exists to be documented and used by ServiceLoader.
    }

    @Override
    protected Object parse(String json) {
        return toNeutral(JsonParser.parseString(json));
    }

    @Override
    protected Object convertUnsupported(Object value, Class<?> type) {
        return gson.fromJson(gson.toJsonTree(value), type);
    }

    private Object toNeutral(JsonElement node) {
        return ModelJsonMapper.toNeutralJsonValue(node, GSON_TREE_ADAPTER);
    }

    private static final ModelJsonMapper.JsonTreeAdapter<JsonElement> GSON_TREE_ADAPTER = ModelJsonMapper
            .jsonTreeAdapter(node -> node == null || node.isJsonNull(), JsonElement::isJsonObject,
                    JsonElement::isJsonArray, node -> node.isJsonPrimitive() && node.getAsJsonPrimitive().isString(),
                    node -> node.isJsonPrimitive() && node.getAsJsonPrimitive().isBoolean(),
                    node -> node.isJsonPrimitive() && node.getAsJsonPrimitive().isNumber()
                            && isIntegral(node.getAsJsonPrimitive()),
                    node -> node.isJsonPrimitive() && node.getAsJsonPrimitive().isNumber()
                            && !isIntegral(node.getAsJsonPrimitive()),
                    node -> node.getAsJsonPrimitive().getAsString(), node -> node.getAsJsonPrimitive().getAsBoolean(),
                    node -> node.getAsJsonPrimitive().getAsBigInteger(), JsonElement::getAsBigDecimal,
                    node -> node.getAsJsonObject().entrySet(), GsonJsonCodec::arrayElements);

    private static boolean isIntegral(JsonPrimitive primitive) {
        String text = primitive.getAsString();
        return text.indexOf('.') < 0 && text.indexOf('e') < 0 && text.indexOf('E') < 0;
    }

    private static Iterable<JsonElement> arrayElements(JsonElement node) {
        List<JsonElement> values = new ArrayList<>(node.getAsJsonArray().size());
        node.getAsJsonArray().forEach(values::add);
        return values;
    }
}
