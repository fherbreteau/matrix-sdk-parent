package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.UserDirectoryManagement;
import io.github.fherbreteau.matrix_client.core.internal.model.UpgradeRoomResponse;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.state.room.Create;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.UpgradeRoomRequest;
import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MediaManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.exception.NotFoundMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomIdBody;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.room.membership.JoinRoomRequest;

class VersionAwareRequestTest {

    private final JsonCodecTester codec = new JsonCodecTester();
    private final List<URI> requests = new ArrayList<>();
    private final List<String> logs = new ArrayList<>();
    private final Logger logger = Logger.getLogger("io.github.fherbreteau.matrix_client.core.internal");
    private final Handler handler = new Handler() {
        @Override
        public void publish(LogRecord logRecord) {
            logs.add(logRecord.getLevel() + " " + logRecord.getMessage());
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
    private Function<String, Response> responses = path -> new Response(200, Map.of(), "ok");

    @BeforeEach
    void captureLogs() {
        logger.addHandler(handler);
        codec.registerDeserialization("unrecognized", new ErrorBody("M_UNRECOGNIZED", "Unrecognized", null));
        codec.registerDeserialization("missing", new ErrorBody("M_NOT_FOUND", "Missing", null));
    }

    @AfterEach
    void releaseLogs() {
        logger.removeHandler(handler);
    }

    @Test
    void usesDeprecatedMediaEndpointsOnAServerBeforeAuthenticatedMedia() {
        client(Map.of(), "v1.10").mediaManagement().download("example.org", "media", null);

        assertThat(paths()).containsExactly("/_matrix/media/v3/download/example.org/media");
        assertThat(logs).anyMatch(log -> log.startsWith("INFO Using the deprecated endpoint"));
    }

    @Test
    void usesAuthenticatedMediaFlaggedAsPreStable() {
        client(Map.of("org.matrix.msc3916.stable", true), "v1.10").mediaManagement().download("example.org", "media",
                null);

        assertThat(paths()).containsExactly("/_matrix/client/v1/media/download/example.org/media");
        assertThat(logs).anyMatch(log -> log.startsWith("WARNING") && log.contains("pre-stable"));
    }

    @Test
    void retriesMediaOnceWhenTheEndpointIsNotRecognized() {
        responses = path -> new Response(404, Map.of(), "unrecognized");
        MatrixClient client = client(Map.of(), "v1.11");
        MediaManagement media = client.mediaManagement();

        assertThatExceptionOfType(ResponseMatrixException.class)
                .isThrownBy(() -> media.download("example.org", "media", null));

        assertThat(paths()).containsExactly("/_matrix/client/v1/media/download/example.org/media",
                "/_matrix/media/v3/download/example.org/media");
    }

    @Test
    void doesNotRetryMediaAfterAnotherError() {
        responses = path -> new Response(404, Map.of(), "missing");
        MatrixClient client = client(Map.of(), "v1.11");
        MediaManagement media = client.mediaManagement();

        assertThatExceptionOfType(NotFoundMatrixException.class)
                .isThrownBy(() -> media.download("example.org", "media", null));

        assertThat(paths()).containsExactly("/_matrix/client/v1/media/download/example.org/media");
    }

    @Test
    void warnsAboutAParameterNewerThanTheServer() {
        client(Map.of(), "v1.10").mediaManagement().thumbnail("example.org", "media", 32, 32, "scale", null, true);

        assertThat(requests.getFirst().getQuery()).contains("animated=true");
        assertThat(logs).anyMatch(log -> log.startsWith("WARNING") && log.contains("may ignore"));
    }

    @Test
    void sendsServerNameAlongsideVia() {
        codec.registerSerialization(JoinRoomRequest.class, "{}");
        codec.registerDeserialization("ok", new RoomIdBody(RoomId.of("!room:example.org")));

        client(Map.of(), "v1.10").joinRoom(RoomIdOrAlias.of("#room:example.org"), null, null,
                List.of("one.org", "two.org"));

        assertThat(requests.getFirst().getQuery()).contains("via=one.org", "via=two.org", "server_name=one.org",
                "server_name=two.org");
    }

    @Test
    void warnsAboutAdditionalCreatorsOnRoomCreationAndUpgrade() {
        codec.registerSerialization(CreateRoomRequest.class, "{}");
        codec.registerSerialization(UpgradeRoomRequest.class, "{}");
        codec.registerDeserialization("ok", new RoomIdBody(RoomId.of("!room:example.org")));
        MatrixClient client = client(Map.of(), "v1.10");
        List<UserId> creators = List.of(UserId.of("@bob:example.org"));
        Create creation = new Create(creators, null, null, null, null, null, null);

        RoomManagement room = client.createRoom(
                new CreateRoomRequest(creation, null, null, null, null, null, null, null, null, null, null, null));
        codec.registerDeserialization("ok", new UpgradeRoomResponse(RoomId.of("!new:example.org")));
        room.upgrade(creators, "12");

        assertThat(logs).filteredOn(log -> log.startsWith("WARNING") && log.contains("may ignore")).hasSize(2);
    }

    @Test
    void sendsCustomProfileFieldsAndMutualRoomsFlaggedAsPreStable() {
        codec.registerSerialization(LinkedHashMap.class, "{}");
        MatrixClient client = client(
                Map.of("uk.tcpip.msc4133.stable", true, "uk.half-shot.msc2666.query_mutual_rooms.stable", true),
                "v1.10");
        UserId user = UserId.of("@bob:example.org");

        client.profileManagement().setProfileKey(user, "org.example.field", "value");
        client.userDirectoryManagement().getMutualRooms(user, null, null);

        assertThat(paths()).containsExactly("/_matrix/client/v3/profile/@bob:example.org/org.example.field",
                "/_matrix/client/v1/mutual_rooms");
        assertThat(logs).filteredOn(log -> log.startsWith("WARNING") && log.contains("pre-stable")).hasSize(2);
    }

    @Test
    void surfacesTheServerErrorForAFeatureNewerThanTheServer() {
        responses = path -> new Response(404, Map.of(), "unrecognized");
        UserDirectoryManagement directory = client(Map.of(), "v1.10").userDirectoryManagement();
        UserId user = UserId.of("@bob:example.org");

        assertThatExceptionOfType(ResponseMatrixException.class)
                .isThrownBy(() -> directory.getMutualRooms(user, null, null));

        assertThat(paths()).containsExactly("/_matrix/client/v1/mutual_rooms");
    }

    private List<String> paths() {
        return requests.stream().map(URI::getPath).toList();
    }

    private MatrixClient client(Map<String, Boolean> flags, String version) {
        codec.registerDeserialization("versions", new VersionsResponse(flags, List.of(version)));
        Transport transport = new Transport() {
            @Override
            public Response execute(Request request) {
                if (request.url().getPath().endsWith("/versions")) {
                    return new Response(200, Map.of(), "versions");
                }
                requests.add(request.url());
                return responses.apply(request.url().getPath());
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                return CompletableFuture.completedFuture(execute(request));
            }
        };
        return new MatrixClientImpl(URI.create("https://matrix.example"), false, codec, transport,
                MatrixAuthenticationProvider.withFixedToken("@alice:example.org", "token"));
    }
}
