package io.github.fherbreteau.matrix_client.test.homeserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.lang.reflect.Proxy;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExtensionContext;

import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.test.EnableMatrix;
import io.github.fherbreteau.matrix_client.test.coverage.EndpointInventory;

/** The recording of requests, its verification and the feature requirements, without a server. */
class HomeserverFixtureTest {

    private static final URI URL = URI.create("http://localhost/_matrix/client/versions");

    @Test
    void recordsEveryKindOfRequestAndKeepsStreaming() {
        RecordingTransport.Recorder recorder = new RecordingTransport.Recorder();
        Transport recording = new RecordingTransport(new Streaming(), recorder);

        recording.get(URL, Map.of());
        recording.postAsync(URL, Map.of(), "{}").join();
        recording.executeStreaming(new StreamingRequest(Method.PUT, URL, Map.of(), null, -1));
        recording.executeStreamingAsync(new StreamingRequest(Method.DELETE, URL, Map.of(), null, -1)).join();

        assertThat(recording.supportsStreaming()).isTrue();
        assertThat(recorder.requests()).extracting(RecordingTransport.Sent::method).containsExactly(Method.GET,
                Method.POST, Method.PUT, Method.DELETE);
        assertThat(recorder.requests()).extracting(RecordingTransport.Sent::rawPath)
                .containsOnly("/_matrix/client/versions");
    }

    @Test
    void failsWhenADeclaredEndpointWasNotSent() {
        EndpointInventory inventory = EndpointInventory
                .parse(List.of("GET /_matrix/client/versions tested SomeTest", "POST /b tested SomeTest"));
        List<RecordingTransport.Sent> requests = List
                .of(new RecordingTransport.Sent(Method.GET, "/_matrix/client/versions"));

        assertThatExceptionOfType(AssertionError.class)
                .isThrownBy(() -> HomeserverExtension.verify(inventory, "SomeTest", requests))
                .withMessageContaining("POST /b").withMessageNotContaining("versions");
    }

    @Test
    void skipsAClassWithTheNameOfTheMissingFeature() {
        FeatureCondition condition = new FeatureCondition();

        ConditionEvaluationResult missing = condition.evaluateExecutionCondition(context(NoRegistration.class));
        ConditionEvaluationResult offered = condition.evaluateExecutionCondition(context(Registration.class));

        assertThat(missing.isDisabled()).isTrue();
        assertThat(missing.getReason()).hasValueSatisfying(reason -> assertThat(reason).contains("REGISTRATION"));
        assertThat(offered.isDisabled()).isFalse();
    }

    @Test
    void skipsOnlyTheTestWhichNeedsTheMissingFeature() throws NoSuchMethodException {
        FeatureCondition condition = new FeatureCondition();
        java.lang.reflect.Method test = Registration.class.getDeclaredMethod("needsRefreshTokens");

        assertThat(condition.evaluateExecutionCondition(context(Registration.class)).isDisabled()).isFalse();
        assertThat(condition.evaluateExecutionCondition(context(Registration.class, test)).getReason())
                .hasValueSatisfying(reason -> assertThat(reason).contains("REFRESH_TOKENS"));
    }

    private static ExtensionContext context(Class<?> testClass) {
        return context(testClass, null);
    }

    private static ExtensionContext context(Class<?> testClass, java.lang.reflect.Method testMethod) {
        return (ExtensionContext) Proxy.newProxyInstance(ExtensionContext.class.getClassLoader(),
                new Class<?>[] { ExtensionContext.class }, (proxy, method, args) -> switch (method.getName()) {
                case "getRequiredTestClass" -> testClass;
                case "getTestClass", "getElement" -> Optional.of(testClass);
                case "getTestMethod" -> Optional.ofNullable(testMethod);
                default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    @EnableMatrix(image = "matrixdotorg/synapse:v1.164.1")
    @RequiresFeatures(Feature.REGISTRATION)
    private static final class NoRegistration {
    }

    @EnableMatrix(image = "matrixdotorg/synapse:v1.164.1", userRegistration = true)
    @RequiresFeatures(Feature.REGISTRATION)
    private static final class Registration {
        @RequiresFeatures(Feature.REFRESH_TOKENS)
        void needsRefreshTokens() {
            throw new UnsupportedOperationException("Reflection fixture only");
        }
    }

    private static final class Streaming implements Transport {
        @Override
        public Response execute(Request request) {
            return new Response(200, Map.of(), "{}");
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return CompletableFuture.completedFuture(execute(request));
        }

        @Override
        public boolean supportsStreaming() {
            return true;
        }

        @Override
        public StreamingResponse executeStreaming(StreamingRequest request) {
            return null;
        }

        @Override
        public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
            return CompletableFuture.completedFuture(null);
        }
    }
}
