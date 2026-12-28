package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.TransportTester;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse.Capabilities;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse.Capabilities.RoomVersionsCapability;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;

class UnknownValuesTest {

    private static final URI BASE = URI.create("https://matrix.example");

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
        UnknownValues.forgetAll();
        previousLevel = logger.getLevel();
        logger.setLevel(Level.ALL);
        logger.addHandler(handler);
    }

    @AfterEach
    void restoreLogger() {
        logger.removeHandler(handler);
        logger.setLevel(previousLevel);
        UnknownValues.forgetAll();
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
    void stopsLoggingOnceTheLimitIsReached() {
        for (int i = 0; i <= UnknownValues.LIMIT; i++) {
            UnknownValues.errorCode("ORG_EXAMPLE_" + i);
        }

        assertThat(logged).hasSize(UnknownValues.LIMIT).doesNotContain("error code ORG_EXAMPLE_" + UnknownValues.LIMIT);
    }

    @Test
    void knowsTheErrorCodesAddedAfterTheMinimumVersion() {
        UnknownValues.errorCode("M_UNKNOWN_DEVICE");
        UnknownValues.errorCode("M_USER_LIMIT_EXCEEDED");

        assertThat(logged).isEmpty();
    }

    @Test
    void logsUnknownLoginTypesCapabilitiesAndRoomVersions() {
        JsonCodecTester codec = new JsonCodecTester();
        codec.registerDeserialization("logins", new LoginFlowsResponse(
                List.of(new LoginFlowsResponse.LoginFlow(null, null, null, "org.example.login"))));
        codec.registerDeserialization("capabilities",
                new CapabilitiesResponse(new Capabilities(null, null, null, null, null, null,
                        new RoomVersionsCapability(Map.of("org.example.room", "unstable"), "11"), null, null,
                        Map.of("org.example.capability", Map.of()))));
        TransportTester transport = new TransportTester();
        transport.registerRequestResponse(get("/_matrix/client/v3/login"), new Response(200, Map.of(), "logins"));
        transport.registerRequestResponse(get("/_matrix/client/v3/capabilities"),
                new Response(200, Map.of(), "capabilities"));
        MatrixClient client = new MatrixClientImpl(BASE, false, codec, transport,
                (uri, jsonCodec, authTransport) -> new AnonymousAuthentication());

        client.getLegacyLogins();
        client.getCapabilities();

        assertThat(logged).containsExactlyInAnyOrder("login type org.example.login",
                "capability org.example.capability", "room version org.example.room");
    }

    private static Request get(String path) {
        return new Request(Method.GET, URI.create(BASE + path), Map.of(), null);
    }

    private static final class AnonymousAuthentication implements MatrixAuthentication {
        @Override
        public boolean isAuthenticated() {
            return false;
        }

        @Override
        public Map<String, String> buildAuthenticationHeaders(boolean required) {
            return Map.of();
        }

        @Override
        public UserId userId() {
            throw new NoSuchElementException();
        }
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
