package io.github.fherbreteau.matrix_client.core.internal;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;

class SessionHolder {

    // A lock, not a monitor: it is held during requests, and virtual threads must not be pinned meanwhile.
    private final Lock lock = new ReentrantLock();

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

    LoginResponse authenticate() {
        lock.lock();
        try {
            if (currentSession == null) {
                currentSession = provider.get();
            }
            return currentSession;
        } finally {
            lock.unlock();
        }
    }

    void accept(LoginResponse session) {
        lock.lock();
        try {
            currentSession = session;
        } finally {
            lock.unlock();
        }
    }

    void refresh() {
        lock.lock();
        try {
            currentSession = refresher.apply(currentSession);
        } finally {
            lock.unlock();
        }
    }

    LoginResponse refreshIfCurrent(LoginResponse session) {
        while (true) {
            CompletableFuture<LoginResponse> pending;
            lock.lock();
            try {
                if (currentSession != session) {
                    return currentSession;
                }
                pending = refreshInFlight;
                if (pending == null) {
                    currentSession = refresher.apply(currentSession);
                    return currentSession;
                }
            } finally {
                lock.unlock();
            }
            pending.join();
        }
    }

    CompletableFuture<LoginResponse> refreshIfCurrentAsync(LoginResponse session,
            Function<LoginResponse, CompletableFuture<LoginResponse>> asyncRefresher) {
        CompletableFuture<LoginResponse> result;
        lock.lock();
        try {
            if (currentSession != session) {
                return CompletableFuture.completedFuture(currentSession);
            }
            if (refreshInFlight != null) {
                return refreshInFlight;
            }
            result = new CompletableFuture<>();
            refreshInFlight = result;
        } finally {
            lock.unlock();
        }
        try {
            asyncRefresher.apply(session).whenComplete((refreshed, failure) -> {
                lock.lock();
                try {
                    if (failure == null) {
                        currentSession = refreshed;
                    }
                    refreshInFlight = null;
                } finally {
                    lock.unlock();
                }
                if (failure == null) {
                    result.complete(refreshed);
                } else {
                    result.completeExceptionally(failure);
                }
            });
        } catch (RuntimeException failure) {
            lock.lock();
            try {
                refreshInFlight = null;
            } finally {
                lock.unlock();
            }
            result.completeExceptionally(failure);
        }
        return result;
    }

    void clear() {
        lock.lock();
        try {
            currentSession = null;
        } finally {
            lock.unlock();
        }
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