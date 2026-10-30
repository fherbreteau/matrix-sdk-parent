/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package io.github.fherbreteau.matrix_client.core.auth;

import java.util.Map;

public interface MatrixAuthentication {

    public boolean isAuthenticated();

    public Map<String, String> buildAuthenticationHeaders(boolean required);

    public void refresh();
}
