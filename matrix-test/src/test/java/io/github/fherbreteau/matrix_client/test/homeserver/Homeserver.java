package io.github.fherbreteau.matrix_client.test.homeserver;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Predicate;
import java.util.function.Supplier;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.Preset;

/**
 * Fixtures of a test class on a homeserver. Everything is created through the SDK with unique names, so that the tests
 * do not depend on a fresh server.
 */
public final class Homeserver implements AutoCloseable {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final URI baseUri;
    private final String serverName;
    private final RecordingTransport.Recorder recorder;
    private final List<MatrixClient> clients = new CopyOnWriteArrayList<>();

    Homeserver(URI baseUri, String serverName, RecordingTransport.Recorder recorder) {
        this.baseUri = baseUri;
        this.serverName = serverName;
        this.recorder = recorder;
    }

    public URI baseUri() {
        return baseUri;
    }

    /** The server name which ends the IDs of local users, rooms and aliases. */
    public String serverName() {
        return serverName;
    }

    /** A name which no other test run uses. */
    public static String unique(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().replace("-", "");
    }

    /** Wraps a transport so that its requests count for the coverage of the test class. */
    public Transport recording(Transport transport) {
        return new RecordingTransport(transport, recorder);
    }

    /** A factory with the primary provider pair, the JDK transport and Jackson 2. */
    public MatrixClientFactory factory() {
        return MatrixClientFactory.factory(baseUri).jsonCodec(new Jackson2JsonCodec())
                .transport(recording(new JdkHttpTransport()));
    }

    /** A client of a user, closed after the test class. */
    public MatrixClient client(String username, String password) {
        return closedAfterwards(factory().withUsernamePassword(username, password).build());
    }

    /** A client which is never logged in, for the requests which need no authentication. */
    public MatrixClient anonymous() {
        return client(unique("nobody"), "unused");
    }

    /** Closes a client after the test class. */
    public MatrixClient closedAfterwards(MatrixClient client) {
        clients.add(client);
        return client;
    }

    /** Registers a new user. */
    public TestUser register() {
        String username = unique("user");
        String password = unique("password");
        MatrixClient client = client(username, password);
        RegisterRequest request = new RegisterRequest(new AuthenticationData("m.login.dummy", null, Map.of()), null,
                true, null, password, null, null, username);
        return new TestUser(client.userManagement().registerUser(request).userId(), password, client);
    }

    /** Creates a room which anyone can join. */
    public static RoomManagement createPublicRoom(TestUser creator) {
        return creator.client().createRoom(room(Preset.PUBLIC_CHAT));
    }

    /** Creates a room which users join when invited. */
    public static RoomManagement createPrivateRoom(TestUser creator) {
        return creator.client().createRoom(room(Preset.PRIVATE_CHAT));
    }

    private static CreateRoomRequest room(Preset preset) {
        return new CreateRoomRequest(null, null, null, null, null, null, null, preset, null, null, null, null);
    }

    /** Polls what the server computes in the background until it is as expected, for a limited time. */
    public static <T> T await(Supplier<T> request, Predicate<? super T> expected) {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        T value = request.get();
        while (!expected.test(value)) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Not obtained within " + TIMEOUT + ", last value: " + value);
            }
            LockSupport.parkNanos(Duration.ofMillis(200).toNanos());
            value = request.get();
        }
        return value;
    }

    @Override
    public void close() {
        clients.forEach(client -> {
            try {
                client.close();
            } catch (Exception e) {
                throw new IllegalStateException("Unable to close a client", e);
            }
        });
        clients.clear();
    }
}
