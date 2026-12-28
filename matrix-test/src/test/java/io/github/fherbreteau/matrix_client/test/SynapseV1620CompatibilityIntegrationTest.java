package io.github.fherbreteau.matrix_client.test;

import io.github.fherbreteau.matrix_client.test.EnableMatrix.RateLimit;
import io.github.fherbreteau.matrix_client.test.EnableMatrix.RateLimitName;

@EnableMatrix(image = "matrixdotorg/synapse:v1.162.0", rateLimits = {
        @RateLimit(name = RateLimitName.LOGIN_ADDRESS, perSecond = 100, burstCount = 100),
        @RateLimit(name = RateLimitName.LOGIN_ACCOUNT, perSecond = 100, burstCount = 100) })
class SynapseV1620CompatibilityIntegrationTest extends VersionCompatibilityScenarios {
}
