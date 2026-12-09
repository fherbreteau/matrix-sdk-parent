package io.github.fherbreteau.matrix_client.test;

import java.net.URI;
import java.util.List;

/** Provides access to a Synapse instance started for an integration test. */
public interface MatrixServer {

    /**
     * Returns the base URI of the homeserver's client-server API.
     *
     * @return the base URI
     */
    URI baseUri();

    /**
     * Returns the configured Docker image reference.
     *
     * @return the image reference
     */
    String image();

    /**
     * Returns the test account username (full Matrix user ID).
     *
     * @return test account user ID
     */
    String username();

    /**
     * Returns the test account password.
     *
     * @return test account password
     */
    String password();

    /**
     * Returns whether the test account is a server administrator.
     *
     * @return {@code true} if the account is an administrator
     */
    boolean testUserAdmin();

    /**
     * Returns whether invitations to local users are restricted to server administrators.
     *
     * @return {@code true} if non-admin invitations are blocked
     */
    boolean adminsOnlyInvitations();

    /**
     * Returns the immutable registrations configured on this server.
     *
     * @return configured registrations
     */
    List<ApplicationServiceRegistration> applicationServices();

    /**
     * Finds an application-service registration by ID.
     *
     * @param id the registration ID
     * @return the matching registration
     * @throws IllegalArgumentException if no registration has this ID
     */
    ApplicationServiceRegistration applicationService(String id);
}
