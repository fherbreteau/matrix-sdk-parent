package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;

class UnknownValuesTest {

    private final List<String> logged = new ArrayList<>();
    private final Logger logger = Logger.getLogger(UnknownValues.class.getName());
    private final Handler handler = new Handler() {
        @Override
        public void publish(LogRecord logRecord) {
            logged.add(logRecord.getParameters()[0] + " " + logRecord.getParameters()[1]);
        }

        @Override
        public void flush() {
            // Nothing is buffered
        }

        @Override
        public void close() {
            // Nothing to release
        }
    };
    private Level previousLevel;

    @BeforeEach
    void captureDebugLogs() {
        previousLevel = logger.getLevel();
        logger.setLevel(Level.ALL);
        logger.addHandler(handler);
    }

    @AfterEach
    void restoreLogger() {
        logger.removeHandler(handler);
        logger.setLevel(previousLevel);
    }

    @Test
    void logsEachUnknownValueOncePerKind() {
        UnknownValues.errorCode("ORG_EXAMPLE_ONCE");
        UnknownValues.errorCode("ORG_EXAMPLE_ONCE");
        UnknownValues.loginType("ORG_EXAMPLE_ONCE");
        UnknownValues.errorCode("M_FORBIDDEN");
        UnknownValues.errorCode(null);

        assertThat(logged).containsExactly("error code ORG_EXAMPLE_ONCE", "login type ORG_EXAMPLE_ONCE");
    }

    @Test
    void keepsAndLogsAnUnknownEventType() {
        EventMapperImpl mapper = new EventMapperImpl();

        assertThat(mapper.map("org.example.unknown_once", Map.of("key", "value")))
                .isEqualTo(new UnknownEventContent("org.example.unknown_once", Map.of("key", "value")));
        mapper.map("org.example.unknown_once", Map.of());

        assertThat(logged).containsExactly("event type org.example.unknown_once");
    }
}
