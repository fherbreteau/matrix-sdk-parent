package io.github.fherbreteau.matrix_client.core.internal;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;

class SessionHolder {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_TOKEN = "Bearer %s";

    private volatile LoginResponse currentSession;
    private final Supplier<LoginResponse> provider;
    private final UnaryOperator<LoginResponse> refresher;
    private CompletableFuture<LoginResponse> refreshInFlight;

    SessionHolder(Supplier<LoginResponse> provider, UnaryOperator<LoginResponse> refresher) {
        this.provider = provider;
        this.refresher = refresher;
    }

    synchronized LoginResponse authenticate() {
        if (currentSession == null) {
            currentSession = provider.get();
        }
        return currentSession;
    }

    synchronized void refresh() {
        currentSession = refresher.apply(currentSession);
    }

    LoginResponse refreshIfCurrent(LoginResponse session) {
        while (true) {
            CompletableFuture<LoginResponse> pending;
            synchronized (this) {
                if (currentSession != session) {
                    return currentSession;
                }
                pending = refreshInFlight;
                if (pending == null) {
                    currentSession = refresher.apply(currentSession);
                    return currentSession;
                }
            }
            pending.join();
        }
    }

    CompletableFuture<LoginResponse> refreshIfCurrentAsync(LoginResponse session,
            Function<LoginResponse, CompletableFuture<LoginResponse>> asyncRefresher) {
        CompletableFuture<LoginResponse> result;
        synchronized (this) {
            if (currentSession != session) {
                return CompletableFuture.completedFuture(currentSession);
            }
            if (refreshInFlight != null) {
                return refreshInFlight;
            }
            result = new CompletableFuture<>();
            refreshInFlight = result;
        }
        try {
            asyncRefresher.apply(session).whenComplete((refreshed, failure) -> {
                synchronized (this) {
                    if (failure == null) {
                        currentSession = refreshed;
                    }
                    refreshInFlight = null;
                }
                if (failure == null) {
                    result.complete(refreshed);
                } else {
                    result.completeExceptionally(failure);
                }
            });
        } catch (RuntimeException failure) {
            synchronized (this) {
                refreshInFlight = null;
            }
            result.completeExceptionally(failure);
        }
        return result;
    }

    synchronized void clear() {
        currentSession = null;
    }

    boolean isAuthenticated() {
        return currentSession != null;
    }

    Map<String, String> buildAuthenticationHeaders() {
        LoginResponse session = currentSession;
        if (session == null) {
            return Map.of();
        }
        return Map.of(AUTHORIZATION_HEADER, String.format(BEARER_TOKEN, session.accessToken()));
    }

    LoginResponse currentSession() {
        return currentSession;
    }

    public UserId userId() {
        return Optional.ofNullable(currentSession).map(LoginResponse::userId).orElseThrow();
    }
}