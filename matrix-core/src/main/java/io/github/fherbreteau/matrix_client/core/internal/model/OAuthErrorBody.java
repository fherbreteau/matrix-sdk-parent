package io.github.fherbreteau.matrix_client.core.internal.model;

/** Error response of the OAuth 2.0 endpoints (RFC 6749, section 5.2). */
public record OAuthErrorBody(String error, String errorDescription) {
}
