package io.github.fherbreteau.matrix_client.core;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Function;

import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse.FlowInformation;

/**
 * Drives the User-Interactive Authentication of one operation: it keeps the server {@code session}, exposes what the
 * homeserver asks for and sends the operation again with each submitted stage until the server accepts it.
 * <p>
 * The operation is any function passing its {@link AuthenticationData} argument to the homeserver, directly or inside a
 * request object. The argument is {@code null} for the first attempt. The flow does not complete stages for the user.
 *
 * <pre>{@code
 * InteractiveAuthentication<Void> flow = InteractiveAuthentication.startAction(client,
 *         auth -> client.deviceManagement().deleteDevice(deviceId, auth));
 * if (!flow.isComplete()) {
 *     flow.submit("m.login.password", Map.of("identifier", identifier, "password", password));
 * }
 * }</pre>
 * <p>
 * All calls block. An instance may be shared between threads: attempts are sent one at a time.
 *
 * @param <T> the result of the operation, {@link Void} for an operation without one
 * @spec https://spec.matrix.org/v1.19/client-server-api/#user-interactive-authentication-api User-Interactive
 *       Authentication API
 */
public final class InteractiveAuthentication<T> {

    private final MatrixClient client;
    private final Function<AuthenticationData, T> operation;
    private final ReentrantLock lock = new ReentrantLock();
    private final AtomicReference<State<T>> state = new AtomicReference<>(new State<>(false, null, null, null));

    private InteractiveAuthentication(MatrixClient client, Function<AuthenticationData, T> operation) {
        this.client = requireNonNull(client);
        this.operation = requireNonNull(operation);
    }

    /**
     * Sends the first attempt of an operation that returns a result.
     *
     * @param <T>       the result of the operation
     * @param client    the client the operation is sent with
     * @param operation the operation, applied to the authentication data of each attempt
     * @return the flow, already complete when the server asks for no authentication
     * @throws MatrixException      if the attempt fails for another reason than missing authentication
     * @throws NullPointerException if an argument is {@code null}
     */
    public static <T> InteractiveAuthentication<T> start(MatrixClient client,
            Function<AuthenticationData, T> operation) {
        InteractiveAuthentication<T> flow = new InteractiveAuthentication<>(client, operation);
        flow.attempt(null);
        return flow;
    }

    /**
     * Sends the first attempt of an operation without result.
     *
     * @param client    the client the operation is sent with
     * @param operation the operation, given the authentication data of each attempt
     * @return the flow, already complete when the server asks for no authentication
     * @throws MatrixException      if the attempt fails for another reason than missing authentication
     * @throws NullPointerException if an argument is {@code null}
     */
    public static InteractiveAuthentication<Void> startAction(MatrixClient client,
            Consumer<AuthenticationData> operation) {
        requireNonNull(operation);
        return start(client, auth -> {
            operation.accept(auth);
            return null;
        });
    }

    /**
     * Submits the data of a stage, with the current session.
     *
     * @param type       the authentication type of the stage, for example {@code m.login.password}
     * @param properties the keys specific to that type, or {@code null} if it has none
     * @return {@code true} if the server accepted the operation; {@code false} if it asks for more, including when the
     *         stage failed, which {@link #errorCode()} then reports
     * @throws AdditionalAuthenticationRequiredMatrixException if the server asks for authentication again without
     *                                                             reporting an error nor completing a new stage, for
     *                                                             example because the operation ignores its argument
     * @throws MatrixException                                 if the attempt fails for another reason than
     *                                                             authentication; the flow can still be used
     * @throws IllegalStateException                           if the flow is already complete
     * @throws NullPointerException                            if {@code type} is {@code null}
     */
    public boolean submit(String type, Map<String, Object> properties) {
        requireNonNull(type);
        return attempt(new Submission(type, properties));
    }

    /**
     * Sends only the current session, to continue after a stage completed out of band, such as on the fallback web
     * page.
     *
     * @return {@code true} if the server accepted the operation; {@code false} if the stage is still pending
     * @throws MatrixException       if the attempt fails for another reason than authentication
     * @throws IllegalStateException if the flow is already complete
     */
    public boolean acknowledge() {
        return attempt(new Submission(null, null));
    }

    /**
     * Returns the address of the web page on which the user can complete a stage in a browser. Call
     * {@link #acknowledge()} afterwards. No request is sent.
     *
     * @param authType the authentication type of the stage
     * @return the fallback address for the current session
     * @throws IllegalStateException if the server gave no session
     * @throws NullPointerException  if {@code authType} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3authauthtypefallbackweb GET
     *       /_matrix/client/v3/auth/{authType}/fallback/web
     */
    public URI fallbackUri(String authType) {
        requireNonNull(authType);
        String session = state.get().session();
        if (session == null) {
            throw new IllegalStateException("The server gave no authentication session");
        }
        return client.authenticationFallbackUri(authType, session);
    }

    /**
     * Indicates whether the server accepted the operation.
     *
     * @return {@code true} once {@link #result()} is available
     */
    public boolean isComplete() {
        return state.get().complete();
    }

    /**
     * Returns the result of the accepted operation.
     *
     * @return the result, {@code null} for an operation without one
     * @throws IllegalStateException if the server has not accepted the operation yet
     */
    public T result() {
        State<T> current = state.get();
        if (!current.complete()) {
            throw new IllegalStateException("The authentication flow is not complete");
        }
        return current.result();
    }

    /**
     * Returns the flows offered by the server: all the stages of one of them must be completed, in order.
     *
     * @return the offered flows, empty if the server asked for no authentication
     */
    public List<FlowInformation> flows() {
        AdditionalAuthenticationRequiredMatrixException challenge = state.get().challenge();
        return challenge == null ? List.of() : challenge.flows();
    }

    /**
     * Returns the stages the server reports as completed.
     *
     * @return the authentication types of the completed stages
     */
    public List<String> completed() {
        return completedStages(state.get().challenge());
    }

    /**
     * Returns the parameters the server gave for the authentication types.
     *
     * @return the parameters keyed by authentication type, empty if there are none
     */
    public Map<String, Map<String, Object>> params() {
        AdditionalAuthenticationRequiredMatrixException challenge = state.get().challenge();
        return challenge == null || challenge.params() == null ? Map.of() : challenge.params();
    }

    /**
     * Returns the session identifying this flow on the server.
     *
     * @return the session, or {@code null} if the server gave none
     */
    public String session() {
        return state.get().session();
    }

    /**
     * Returns the error code of the last failed stage attempt.
     *
     * @return the error code, or {@code null} if the last attempt reported none
     */
    public String errorCode() {
        State<T> current = state.get();
        return current.complete() || current.challenge() == null ? null : current.challenge().getCode();
    }

    /**
     * Returns the message of the last failed stage attempt.
     *
     * @return the message, or {@code null} if the last attempt reported none
     */
    public String errorMessage() {
        State<T> current = state.get();
        return current.complete() || current.challenge() == null ? null : current.challenge().getError();
    }

    private boolean attempt(Submission submission) {
        lock.lock();
        try {
            State<T> previous = state.get();
            if (previous.complete()) {
                throw new IllegalStateException("The authentication flow is already complete");
            }
            AuthenticationData auth = submission == null ? null
                    : new AuthenticationData(submission.type(), previous.session(), submission.properties());
            try {
                T result = operation.apply(auth);
                state.set(new State<>(true, result, previous.challenge(), previous.session()));
                return true;
            } catch (AdditionalAuthenticationRequiredMatrixException challenge) {
                String session = challenge.session() == null ? previous.session() : challenge.session();
                state.set(new State<>(false, null, challenge, session));
                if (auth != null && auth.type() != null && challenge.getCode() == null
                        && new HashSet<>(completedStages(previous.challenge()))
                                .containsAll(completedStages(challenge))) {
                    throw challenge;
                }
                return false;
            }
        } finally {
            lock.unlock();
        }
    }

    private static List<String> completedStages(AdditionalAuthenticationRequiredMatrixException challenge) {
        return challenge == null || challenge.completed() == null ? List.of() : challenge.completed();
    }

    /** What the application submits; the session is added when it is sent. */
    private record Submission(String type, Map<String, Object> properties) {
    }

    private record State<T>(boolean complete, T result, AdditionalAuthenticationRequiredMatrixException challenge,
            String session) {
    }
}
