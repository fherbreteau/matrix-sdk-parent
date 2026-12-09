/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package io.github.fherbreteau.matrix_client.core.auth;

import java.util.Map;
import java.util.NoSuchElementException;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Provides the identity and request headers used to authenticate a Matrix client.
 *
 * <p>
 * This SDK abstraction has no single Matrix specification counterpart; it represents the authentication headers and
 * identity used by requests, which may use different authentication flows.
 */
public interface MatrixAuthentication {

    /**
     * Indicates whether an authenticated session is currently available.
     *
     * @return {@code true} if an authenticated session is available; otherwise {@code false}
     */
    public boolean isAuthenticated();

    /**
     * Builds the authentication headers for a request.
     *
     * @param required whether to establish authentication if no session is currently available
     * @return a map of header names to values; it may be empty when authentication is not required or no session is
     *         available
     * @throws RuntimeException if required authentication cannot be established
     */
    public Map<String, String> buildAuthenticationHeaders(boolean required);

    /**
     * Identifies the user associated with the current authenticated session.
     *
     * @return the authenticated Matrix user
     * @throws NoSuchElementException if no authenticated session is available
     */
    public UserId userId();
}
