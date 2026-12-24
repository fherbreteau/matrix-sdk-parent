package io.github.fherbreteau.matrix_client.jackson3;

import java.util.ArrayList;
import java.util.List;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import io.github.fherbreteau.matrix_client.core.codec.AbstractNeutralJsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.ModelJsonMapper;

/**
 * Jackson 3 implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class Jackson3JsonCodec extends AbstractNeutralJsonCodec {

    private final ObjectMapper mapper;

    /**
     * Creates a codec with the module's default Jackson configuration.
     */
    public Jackson3JsonCodec() {
        mapper = createMapper();
    }

    @Override
    protected Object parse(String json) {
        JsonNode root = mapper.readTree(json);
        if (root.isMissingNode())
            throw new IllegalArgumentException("Empty JSON document");
        return toJavaValue(root);
    }

    @Override
    protected Object convertUnsupported(Object value, Class<?> type) {
        return mapper.treeToValue(mapper.valueToTree(value), type);
    }

    private Object toJavaValue(JsonNode node) {
        return ModelJsonMapper.toNeutralJsonValue(node, JACKSON_TREE_ADAPTER);
    }

    private static final ModelJsonMapper.JsonTreeAdapter<JsonNode> JACKSON_TREE_ADAPTER = ModelJsonMapper
            .jsonTreeAdapter(node -> node == null || node.isNull(), JsonNode::isObject, JsonNode::isArray,
                    JsonNode::isString, JsonNode::isBoolean, JsonNode::isIntegralNumber,
                    JsonNode::isFloatingPointNumber, JsonNode::stringValue, JsonNode::booleanValue,
                    JsonNode::numberValue, JsonNode::decimalValue, JsonNode::properties,
                    Jackson3JsonCodec::arrayElements);

    private static Iterable<JsonNode> arrayElements(JsonNode node) {
        List<JsonNode> values = new ArrayList<>(node.size());
        node.forEach(values::add);
        return values;
    }

    private ObjectMapper createMapper() {
        return JsonMapper.builder().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .configure(DeserializationFeature.USE_BIG_INTEGER_FOR_INTS, false)
                .configure(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS, true)
                .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    }
}
