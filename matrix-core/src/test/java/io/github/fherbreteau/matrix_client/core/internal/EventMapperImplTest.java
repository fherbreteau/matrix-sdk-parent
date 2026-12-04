package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;

class EventMapperImplTest {

    private final EventMapperImpl mapper = new EventMapperImpl(new JsonCodecTester());

    @Test
    void returnsRawContentForUnregisteredEventType() {
        Map<String, Object> content = Map.of("value", 1);

        EventContent result = mapper.map("com.example.unknown", content);

        assertThat(result).isEqualTo(new UnknownEventContent("com.example.unknown", content));
    }

    @Test
    void mapsSdkMessageDiscriminatorDirectlyFromMap() {
        Map<String, Object> content = Map.of("msgtype", "m.text", "body", "hello");

        assertThat(mapper.map("m.room.message", content))
                .isEqualTo(new TextMessage("hello", null, null, null, null, null, Map.of()));
    }

    @Test
    void returnsUnknownContentWhenKnownDiscriminatorConversionFails() {
        Map<String, Object> content = Map.of("msgtype", "m.text", "body", 42);

        assertThat(mapper.map("m.room.message", content)).isEqualTo(new UnknownEventContent("m.room.message", content));
    }

    @Test
    void resolvesDiscriminatorsWithinTheirEventType() {
        EventMapperImpl customMapper = new EventMapperImpl(new JsonCodecTester(), false);
        Map<String, Object> content = Map.of("msgtype", "m.text", "body", "hello");
        customMapper.registerEvent("com.example.message", RoomMessage.class);
        customMapper.registerMessage("com.example.message", "m.text", TextMessage.class);

        assertThat(customMapper.map("com.example.message", content))
                .isEqualTo(new TextMessage("hello", null, null, null, null, null, Map.of()));
    }
}
