package io.github.fherbreteau.matrix_client.core.auth;

import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;

class SessionHolder {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_TOKEN = "Bearer %s";

    private LoginResponse currentSession;
    private final Supplier<LoginResponse> provider;
    private final Function<LoginResponse, LoginResponse> refresher;

    SessionHolder(Supplier<LoginResponse> provider, Function<LoginResponse, LoginResponse> refresher) {
        this.provider = provider;
        this.refresher = refresher;
    }

    LoginResponse authenticate() {
        if (currentSession == null) {
            currentSession = provider.get();
        }
        return currentSession;
    }

    void refresh() {
        currentSession = refresher.apply(currentSession);
    }

    boolean isAuthenticated() {
        return currentSession != null;
    }

    Map<String, String> buildAuthenticationHeaders() {
        if (currentSession == null) {
            return Map.of();
        }
        return Map.of(AUTHORIZATION_HEADER, String.format(BEARER_TOKEN, currentSession.accessToken()));
    }
}