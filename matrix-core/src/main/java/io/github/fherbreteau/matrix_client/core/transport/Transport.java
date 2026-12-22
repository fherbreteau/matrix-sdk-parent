package io.github.fherbreteau.matrix_client.core.transport;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;

/**
 * Sends synchronous or asynchronous HTTP requests for Matrix client operations.
 *
 * <p>
 * This SDK SPI has no direct Matrix specification counterpart; individual requests correspond to endpoint definitions
 * in the Client-Server API.
 */
public interface Transport extends AutoCloseable {

    /**
     * Releases resources owned by this transport.
     *
     * <p>
     * Implementations without owned resources may keep the default no-op implementation.
     */
    @Override
    default void close() {
    }

    /**
     * Sends a GET request.
     *
     * @param url     request URI
     * @param headers request headers
     * @return the HTTP response
     * @throws TransportMatrixException if communication with the server fails
     */
    default Response get(URI url, Map<String, String> headers) {
        return execute(new Request(Method.GET, url, headers, null));
    }

    /**
     * Sends a POST request with a textual body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return the HTTP response
     * @throws TransportMatrixException if communication with the server fails
     */
    default Response post(URI url, Map<String, String> headers, String body) {
        return execute(new Request(Method.POST, url, headers, body));
    }

    /**
     * Sends a POST request with a binary body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return the HTTP response
     * @throws TransportMatrixException if communication with the server fails
     */
    default Response postBinary(URI url, Map<String, String> headers, byte[] body) {
        return execute(new Request(Method.POST, url, headers, null, body));
    }

    /**
     * Sends a PUT request with a textual body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return the HTTP response
     * @throws TransportMatrixException if communication with the server fails
     */
    default Response put(URI url, Map<String, String> headers, String body) {
        return execute(new Request(Method.PUT, url, headers, body));
    }

    /**
     * Sends a PUT request with a binary body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return the HTTP response
     * @throws TransportMatrixException if communication with the server fails
     */
    default Response putBinary(URI url, Map<String, String> headers, byte[] body) {
        return execute(new Request(Method.PUT, url, headers, null, body));
    }

    /**
     * Sends a PATCH request with a textual body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return the HTTP response
     * @throws TransportMatrixException if communication with the server fails
     */
    default Response patch(URI url, Map<String, String> headers, String body) {
        return execute(new Request(Method.PATCH, url, headers, body));
    }

    /**
     * Sends a DELETE request.
     *
     * @param url     request URI
     * @param headers request headers
     * @return the HTTP response
     * @throws TransportMatrixException if communication with the server fails
     */
    default Response delete(URI url, Map<String, String> headers) {
        return execute(new Request(Method.DELETE, url, headers, null));
    }

    /**
     * Executes a request synchronously.
     *
     * <p>
     * The returned response carries every HTTP status the server sent, including 4xx and 5xx error responses; mapping
     * them to a {@code ResponseMatrixException} is the responsibility of the caller (matrix-core), not of the
     * transport.
     *
     * @param request request to send
     * @return the HTTP response, whatever its status
     * @throws TransportMatrixException if communication with the server fails (connection, timeout, I/O, interruption)
     */
    Response execute(Request request) throws TransportMatrixException;

    /**
     * Sends a GET request asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> getAsync(URI url, Map<String, String> headers) {
        return executeAsync(new Request(Method.GET, url, headers, null));
    }

    /**
     * Sends a POST request with a textual body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> postAsync(URI url, Map<String, String> headers, String body) {
        return executeAsync(new Request(Method.POST, url, headers, body));
    }

    /**
     * Sends a POST request with a binary body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> postBinaryAsync(URI url, Map<String, String> headers, byte[] body) {
        return executeAsync(new Request(Method.POST, url, headers, null, body));
    }

    /**
     * Sends a PUT request with a textual body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> putAsync(URI url, Map<String, String> headers, String body) {
        return executeAsync(new Request(Method.PUT, url, headers, body));
    }

    /**
     * Sends a PUT request with a binary body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> putBinaryAsync(URI url, Map<String, String> headers, byte[] body) {
        return executeAsync(new Request(Method.PUT, url, headers, null, body));
    }

    /**
     * Sends a PATCH request with a textual body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> patchAsync(URI url, Map<String, String> headers, String body) {
        return executeAsync(new Request(Method.PATCH, url, headers, body));
    }

    /**
     * Sends a DELETE request asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> deleteAsync(URI url, Map<String, String> headers) {
        return executeAsync(new Request(Method.DELETE, url, headers, null));
    }

    /**
     * Executes a request asynchronously.
     *
     * <p>
     * Like {@link #execute(Request)}, the returned response carries every HTTP status the server sent; the returned
     * future completes exceptionally with a {@link TransportMatrixException} only when communication with the server
     * fails.
     *
     * @param request request to send
     * @return a future completed with the HTTP response, whatever its status
     */
    CompletableFuture<Response> executeAsync(Request request);
}