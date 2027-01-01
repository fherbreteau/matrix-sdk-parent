package io.github.fherbreteau.matrix_client.test.homeserver;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.ExtendWith;

/** Skips a test class, or one test, when the server does not offer one of the features it needs. */
@Inherited
@Target({ ElementType.TYPE, ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(FeatureCondition.class)
public @interface RequiresFeatures {

    /** The needed features. */
    Feature[] value();
}
