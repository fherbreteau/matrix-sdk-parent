package io.github.fherbreteau.matrix_client.test.homeserver;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.ExtendWith;

import io.github.fherbreteau.matrix_client.test.EnableMatrix;
import io.github.fherbreteau.matrix_client.test.EnableMatrix.RateLimit;
import io.github.fherbreteau.matrix_client.test.EnableMatrix.RateLimitName;

/**
 * The plain Synapse which the endpoint tests share: open registration, refresh tokens, a media repository and relaxed
 * rate limits. The test account is named so that every class gets the same configuration, and therefore the same
 * container.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@EnableMatrix(image = "matrixdotorg/synapse:v1.164.1", userRegistration = true, refreshTokens = true, testUserLocalpart = "baseline", testUserPassword = "baseline-password", rateLimits = {
        @RateLimit(name = RateLimitName.MESSAGE, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.REGISTRATION, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.LOGIN_ADDRESS, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.LOGIN_ACCOUNT, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.LOGIN_FAILED_ATTEMPTS, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.JOINS_LOCAL, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.JOINS_PER_ROOM, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.INVITES_PER_ROOM, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.INVITES_PER_USER, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.INVITES_PER_ISSUER, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.MEDIA_CREATE, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.ROOM_CREATION, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.PRESENCE_PER_USER, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.REPORTS, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.USER_DIRECTORY, perSecond = 1000, burstCount = 1000),
        @RateLimit(name = RateLimitName.PROFILE, perSecond = 1000, burstCount = 1000) })
@ExtendWith(HomeserverExtension.class)
@RequiresFeatures(Feature.REGISTRATION)
public @interface BaselineMatrix {
}
