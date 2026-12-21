package io.github.fherbreteau.matrix_client.tck.codec;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.model.events.BasicEvent;

/**
 * Performance contract for large event payloads: decoding must not eagerly convert event contents and must complete
 * within a bounded time for a representative large fixture.
 */
public abstract class SyncPerformanceContractTest extends EventContentContractTest {

    private static final int EVENT_COUNT = 1_000;

    @Test
    @Timeout(10)
    void decodesLargeEventListWithoutEagerConversion() {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < EVENT_COUNT; i++) {
            if (i > 0)
                json.append(',');
            json.append("{\"type\":\"m.room.message\",\"content\":{\"msgtype\":\"m.text\",\"body\":\"message ");
            json.append(i);
            json.append("\"}}");
        }
        json.append(']');

        long start = System.nanoTime();
        List<BasicEvent> events = codec().deserialize(json.toString(),
                new io.github.fherbreteau.matrix_client.core.codec.TypeRef<List<BasicEvent>>() {
                });
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertThat(events).hasSize(EVENT_COUNT);
        assertThat(events.getFirst().content()).containsEntry("body", "message 0");
        assertThat(events.getLast().content()).containsEntry("body", "message " + (EVENT_COUNT - 1));
        // Decoding 1000 events must not eagerly convert contents; the bound is generous for CI machines
        assertThat(elapsedMillis).as("decoding %d events took %d ms", EVENT_COUNT, elapsedMillis).isLessThan(5_000);
    }

    @Test
    @Timeout(10)
    void repeatedDecodingOfSameLargePayloadIsConsistent() {
        List<String> bodies = new ArrayList<>();
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < 500; i++) {
            if (i > 0)
                json.append(',');
            json.append("{\"type\":\"m.custom\",\"content\":{\"index\":").append(i).append("}}");
            bodies.add(String.valueOf(i));
        }
        json.append(']');

        List<BasicEvent> first = codec().deserialize(json.toString(),
                new io.github.fherbreteau.matrix_client.core.codec.TypeRef<List<BasicEvent>>() {
                });
        List<BasicEvent> second = codec().deserialize(json.toString(),
                new io.github.fherbreteau.matrix_client.core.codec.TypeRef<List<BasicEvent>>() {
                });

        assertThat(first).hasSize(500);
        assertThat(second).hasSize(500);
        for (int i = 0; i < 500; i++) {
            assertThat(first.get(i).content()).isEqualTo(second.get(i).content());
        }
    }
}
