package io.github.fherbreteau.matrix_client.model.events.verification;

/**
 * Method used to display the short authentication string (SAS) that the users compare during a SAS verification.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#short-authentication-string-sas-verification Short
 *       Authentication String (SAS) verification
 */
public enum ShortAuthenticationString {
    /**
     * Three numbers of four digits ({@code decimal}), which every SAS implementation must support.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#sas-method-decimal SAS method: decimal
     */
    DECIMAL,
    /**
     * Seven emoji with their names ({@code emoji}).
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#sas-method-emoji SAS method: emoji
     */
    EMOJI
}
