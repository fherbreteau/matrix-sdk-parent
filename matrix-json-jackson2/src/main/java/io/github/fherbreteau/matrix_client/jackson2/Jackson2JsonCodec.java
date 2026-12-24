package io.github.fherbreteau.matrix_client.jackson2;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

import io.github.fherbreteau.matrix_client.core.codec.AbstractNeutralJsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.ModelJsonMapper;

/**
 * Jackson 2 implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class Jackson2JsonCodec extends AbstractNeutralJsonCodec {

    private final ObjectMapper mapper;

    /**
     * Creates a codec with the module's default Jackson configuration.
     */
    public Jackson2JsonCodec() {
        mapper = createMapper();
    }

    @Override
    protected Object parse(String json) {
        try {
            JsonNode root = mapper.readTree(json);
            if (root.isMissingNode())
                throw new IllegalArgumentException("Empty JSON document");
            return toJavaValue(root);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    protected Object convertUnsupported(Object value, Class<?> type) {
        try {
            return mapper.treeToValue(mapper.valueToTree(value), type);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private Object toJavaValue(JsonNode node) {
        return ModelJsonMapper.toNeutralJsonValue(node, JACKSON_TREE_ADAPTER);
    }

    private static final ModelJsonMapper.JsonTreeAdapter<JsonNode> JACKSON_TREE_ADAPTER = ModelJsonMapper
            .jsonTreeAdapter(node -> node == null || node.isNull(), JsonNode::isObject, JsonNode::isArray,
                    JsonNode::isTextual, JsonNode::isBoolean, JsonNode::isIntegralNumber,
                    JsonNode::isFloatingPointNumber, JsonNode::textValue, JsonNode::booleanValue, JsonNode::numberValue,
                    JsonNode::decimalValue, JsonNode::properties, Jackson2JsonCodec::arrayElements);

    private static Iterable<JsonNode> arrayElements(JsonNode node) {
        List<JsonNode> values = new ArrayList<>(node.size());
        node.forEach(values::add);
        return values;
    }

    private ObjectMapper createMapper() {
        return JsonMapper.builder().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .configure(DeserializationFeature.USE_BIG_INTEGER_FOR_INTS, false)
                .configure(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS, true)
                .configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, false)
                .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION).build();
    }
}
