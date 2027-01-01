/**
 * Asynchronous view of the SDK, reached from {@code MatrixClient.async()} and {@code ApplicationService.async()}. Every
 * management operation which calls the homeserver and completes with one result returns a
 * {@link java.util.concurrent.CompletableFuture} here.
 */
package io.github.fherbreteau.matrix_client.core.async;
