package io.github.fherbreteau.matrix_client.test.homeserver;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.TestWatcher;
import org.junit.platform.commons.support.AnnotationSupport;
import org.junit.platform.commons.support.HierarchyTraversalMode;

import io.github.fherbreteau.matrix_client.test.MatrixServer;
import io.github.fherbreteau.matrix_client.test.MatrixServerExtension;
import io.github.fherbreteau.matrix_client.test.coverage.EndpointInventory;
import io.github.fherbreteau.matrix_client.test.coverage.EndpointInventory.Entry;

/**
 * Provides the {@link Homeserver} fixtures and, once every test of a class has passed, verifies that the class sent
 * each endpoint which the inventory attributes to it.
 */
public final class HomeserverExtension implements BeforeAllCallback, AfterAllCallback, ParameterResolver, TestWatcher {

    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace
            .create(HomeserverExtension.class);

    private static final class State {
        private final RecordingTransport.Recorder recorder = new RecordingTransport.Recorder();
        private final Set<String> passed = ConcurrentHashMap.newKeySet();
        private volatile Homeserver homeserver;
    }

    @Override
    public void beforeAll(ExtensionContext context) {
        context.getStore(NAMESPACE).put(State.class, new State());
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        state(context).passed.add(context.getRequiredTestMethod().getName());
    }

    @Override
    public void afterAll(ExtensionContext context) {
        State state = state(context);
        if (state.homeserver != null) {
            state.homeserver.close();
        }
        Class<?> testClass = context.getRequiredTestClass();
        // A filtered or failing run proves nothing about the coverage of the class.
        boolean complete = AnnotationSupport
                .findAnnotatedMethods(testClass, Test.class, HierarchyTraversalMode.TOP_DOWN).stream()
                .filter(method -> !AnnotationSupport.isAnnotated(method, Disabled.class)).map(Method::getName)
                .allMatch(state.passed::contains);
        if (complete) {
            verify(EndpointInventory.load(), testClass.getSimpleName(), state.recorder.requests());
        }
    }

    static void verify(EndpointInventory inventory, String testClass, List<RecordingTransport.Sent> requests) {
        Set<Entry> sent = ConcurrentHashMap.newKeySet();
        requests.forEach(request -> inventory.find(request.method().name(), request.rawPath()).ifPresent(sent::add));
        List<Entry> missing = inventory.testedBy(testClass).stream().filter(entry -> !sent.contains(entry)).toList();
        if (!missing.isEmpty()) {
            throw new AssertionError(testClass + " did not send the endpoints declared as tested by it: " + missing);
        }
    }

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext context) {
        return parameterContext.getParameter().getType() == Homeserver.class;
    }

    @Override
    public synchronized Object resolveParameter(ParameterContext parameterContext, ExtensionContext context) {
        State state = state(context);
        if (state.homeserver == null) {
            MatrixServer server = (MatrixServer) new MatrixServerExtension().resolveParameter(parameterContext,
                    context);
            String serverName = server.username().substring(server.username().indexOf(':') + 1);
            state.homeserver = new Homeserver(server.baseUri(), serverName, state.recorder);
        }
        return state.homeserver;
    }

    private static State state(ExtensionContext context) {
        return context.getStore(NAMESPACE).get(State.class, State.class);
    }
}
