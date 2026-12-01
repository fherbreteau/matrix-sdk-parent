package io.github.fherbreteau.matrix_client.core.transport;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;

/**
 * Sends synchronous or asynchronous HTTP requests for Matrix client operations.
 *
 * <p>
 * This SDK SPI has no direct Matrix specification counterpart; individual requests correspond to endpoint definitions
 * in the Client-Server API.
 */
public interface HttpTransport {

    /**
     * Sends a GET request.
     *
     * @param url     request URI
     * @param headers request headers
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default HttpResponse get(URI url, Map<String, String> headers) {
        return execute(new HttpRequest(HttpMethod.GET, url, headers, null));
    }

    /**
     * Sends a POST request with a textual body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default HttpResponse post(URI url, Map<String, String> headers, String body) {
        return execute(new HttpRequest(HttpMethod.POST, url, headers, body));
    }

    /**
     * Sends a POST request with a binary body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default HttpResponse postBinary(URI url, Map<String, String> headers, byte[] body) {
        return execute(new HttpRequest(HttpMethod.POST, url, headers, null, body));
    }

    /**
     * Sends a PUT request with a textual body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default HttpResponse put(URI url, Map<String, String> headers, String body) {
        return execute(new HttpRequest(HttpMethod.PUT, url, headers, body));
    }

    /**
     * Sends a PUT request with a binary body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default HttpResponse putBinary(URI url, Map<String, String> headers, byte[] body) {
        return execute(new HttpRequest(HttpMethod.PUT, url, headers, null, body));
    }

    /**
     * Sends a PATCH request with a textual body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default HttpResponse patch(URI url, Map<String, String> headers, String body) {
        return execute(new HttpRequest(HttpMethod.PATCH, url, headers, body));
    }

    /**
     * Sends a DELETE request.
     *
     * @param url     request URI
     * @param headers request headers
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default HttpResponse delete(URI url, Map<String, String> headers) {
        return execute(new HttpRequest(HttpMethod.DELETE, url, headers, null));
    }

    /**
     * Executes a request synchronously.
     *
     * @param request request to send
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    HttpResponse execute(HttpRequest request) throws MatrixException;

    /**
     * Sends a GET request asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<HttpResponse> getAsync(URI url, Map<String, String> headers) {
        return executeAsync(new HttpRequest(HttpMethod.GET, url, headers, null));
    }

    /**
     * Sends a POST request with a textual body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<HttpResponse> postAsync(URI url, Map<String, String> headers, String body) {
        return executeAsync(new HttpRequest(HttpMethod.POST, url, headers, body));
    }

    /**
     * Sends a POST request with a binary body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<HttpResponse> postBinaryAsync(URI url, Map<String, String> headers, byte[] body) {
        return executeAsync(new HttpRequest(HttpMethod.POST, url, headers, null, body));
    }

    /**
     * Sends a PUT request with a textual body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<HttpResponse> putAsync(URI url, Map<String, String> headers, String body) {
        return executeAsync(new HttpRequest(HttpMethod.PUT, url, headers, body));
    }

    /**
     * Sends a PUT request with a binary body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<HttpResponse> putBinaryAsync(URI url, Map<String, String> headers, byte[] body) {
        return executeAsync(new HttpRequest(HttpMethod.PUT, url, headers, null, body));
    }

    /**
     * Sends a PATCH request with a textual body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<HttpResponse> patchAsync(URI url, Map<String, String> headers, String body) {
        return executeAsync(new HttpRequest(HttpMethod.PATCH, url, headers, body));
    }

    /**
     * Sends a DELETE request asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<HttpResponse> deleteAsync(URI url, Map<String, String> headers) {
        return executeAsync(new HttpRequest(HttpMethod.DELETE, url, headers, null));
    }

    /**
     * Executes a request asynchronously.
     *
     * @param request request to send
     * @return a future completed with the HTTP response
     */
    CompletableFuture<HttpResponse> executeAsync(HttpRequest request);
}