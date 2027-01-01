package io.github.fherbreteau.matrix_client.test.homeserver;

import java.util.Arrays;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

import io.github.fherbreteau.matrix_client.test.EnableMatrix;

// The features come from the configuration of the container. A server which is already running would
// need another source.
final class FeatureCondition implements ExecutionCondition {

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        Class<?> testClass = context.getRequiredTestClass();
        RequiresFeatures required = AnnotationSupport.findAnnotation(testClass, RequiresFeatures.class).orElse(null);
        EnableMatrix configuration = AnnotationSupport.findAnnotation(testClass, EnableMatrix.class).orElse(null);
        if (required == null) {
            return ConditionEvaluationResult.enabled("No feature is needed");
        }
        return Arrays.stream(required.value())
                .filter(feature -> configuration == null || !feature.offeredBy(configuration)).findFirst()
                .map(feature -> ConditionEvaluationResult.disabled("The server does not offer " + feature))
                .orElseGet(() -> ConditionEvaluationResult.enabled("The server offers the needed features"));
    }
}
