package io.github.fherbreteau.matrix_client.core.transport;

/**
 * Represents an HTTP method supported by the SDK transport abstraction.
 *
 * <p>
 * This SDK abstraction has no single Matrix specification counterpart; endpoint definitions specify the method for each
 * operation.
 */
public enum HttpMethod {
    /** Retrieves a resource without modifying it. */
    GET,
    /** Submits a request, commonly to create or process a resource. */
    POST,
    /** Creates or replaces a resource. */
    PUT,
    /** Partially updates a resource. */
    PATCH,
    /** Removes a resource or performs an endpoint-defined deletion operation. */
    DELETE
}