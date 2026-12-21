package io.github.fherbreteau.matrix_client.tck.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.model.events.BasicEvent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;

/**
 * Shared contract for event content decoding across all JSON codec providers: ordered raw maps, null preservation,
 * raw-tree immutability, wire-name mapping, extra-property behavior, and consistent event conversion outcomes.
 */
public abstract class EventContentContractTest extends JsonCodecContractTest {

    /** Returns the codec implementation under test. */
    protected abstract JsonCodec codec();

    @Test
    void decodesEventContentAsOrderedRawMapPreservingKeyOrder() {
        String json = "{\"type\":\"m.custom\",\"content\":{\"z\":1,\"a\":2,\"m\":3}}";

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        assertThat(event.content().keySet()).containsExactly("z", "a", "m");
    }

    @Test
    void decodesNestedEventContentPreservingOrderAtEveryLevel() {
        String json = "{\"type\":\"m.custom\",\"content\":{\"outer\":{\"y\":1,\"b\":2}}}";

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        @SuppressWarnings("unchecked")
        Map<String, Object> outer = (Map<String, Object>) event.content().get("outer");
        assertThat(outer.keySet()).containsExactly("y", "b");
    }

    @Test
    void preservesJsonNullValuesInEventContent() {
        String json = "{\"type\":\"m.custom\",\"content\":{\"present\":null,\"other\":1}}";

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        assertThat(event.content()).containsKey("present");
        assertThat(event.content().get("present")).isNull();
    }

    @Test
    void decodedEventContentIsRecursivelyImmutable() {
        String json = "{\"type\":\"m.custom\",\"content\":{\"nested\":{\"x\":1},\"list\":[1,2]}}";

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        UnsupportedOperationException topPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> event.content().put("new", "value"));
        assertThat(topPut).isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> nested = (Map<String, Object>) event.content().get("nested");
        UnsupportedOperationException nestedPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> nested.put("new", "value"));
        assertThat(nestedPut).isNotNull();
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) event.content().get("list");
        UnsupportedOperationException listAdd = catchThrowableOfType(UnsupportedOperationException.class,
                () -> list.add(3));
        assertThat(listAdd).isNotNull();
    }

    @Test
    void decodesBasicEventWithRawContentPreservingOrderAndNulls() {
        String json = """
                {"type":"m.custom","content":{"z":1,"a":null,"m":{"y":2,"b":3}}}
                """;

        BasicEvent event = codec().deserialize(json, BasicEvent.class);

        assertThat(event.type()).isEqualTo("m.custom");
        assertThat(event.content().keySet()).containsExactly("z", "a", "m");
        assertThat(event.content().get("a")).isNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> nested = (Map<String, Object>) event.content().get("m");
        assertThat(nested.keySet()).containsExactly("y", "b");
    }

    @Test
    void unknownEventContentIsRecursivelyImmutableAndPreservesOrderAndNulls() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("z", 1);
        nested.put("a", null);
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("body", "hello");
        content.put("nested", nested);
        List<Object> rawList = new ArrayList<>();
        rawList.add("x");
        rawList.add(null);
        content.put("list", rawList);

        UnknownEventContent unknown = new UnknownEventContent("com.example.custom", content);

        assertThat(unknown.content()).isEqualTo(content);
        assertThat(unknown.content().keySet()).containsExactly("body", "nested", "list");
        UnsupportedOperationException topPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> unknown.content().put("new", "value"));
        assertThat(topPut).isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> frozenNested = (Map<String, Object>) unknown.content().get("nested");
        assertThat(frozenNested.get("a")).isNull();
        UnsupportedOperationException nestedPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> frozenNested.put("new", "value"));
        assertThat(nestedPut).isNotNull();
        @SuppressWarnings("unchecked")
        List<Object> frozenList = (List<Object>) unknown.content().get("list");
        assertThat(frozenList).containsExactly("x", null);
        UnsupportedOperationException listAdd = catchThrowableOfType(UnsupportedOperationException.class,
                () -> frozenList.add("y"));
        assertThat(listAdd).isNotNull();
    }

    @Test
    void modelWireNamesAndExtraPropertiesRoundTripConsistently() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("display_name", "Alice");
        value.put("avatar_url", "mxc://example.org/abc");
        value.put("unknown_extra", 42);

        String json = codec().serialize(value);
        assertThat(json).contains("\"display_name\":\"Alice\"");
        assertThat(json).contains("\"unknown_extra\":42");

        @SuppressWarnings("unchecked")
        Map<String, Object> decoded = codec().deserialize(json, new TypeRef<Map<String, Object>>() {
        });
        assertThat(decoded).containsEntry("display_name", "Alice");
        assertThat(((Number) decoded.get("unknown_extra")).intValue()).isEqualTo(42);
    }
}
