package io.github.fherbreteau.matrix_client.model.auth;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.net.URI;
import java.util.Map;

/**
 * Parameters of the {@code m.login.terms} authentication type, found under the {@code m.login.terms} key of the
 * {@code params} of a User-Interactive Authentication response: the policy documents, such as terms of service, that
 * the user must accept to register.
 *
 * @param policies the policy documents to accept, keyed by policy ID (an opaque identifier)
 * @spec https://spec.matrix.org/v1.19/client-server-api/#definition-mloginterms-params m.login.terms params
 * @matrix.added v1.11
 */
public record TermsParams(Map<String, PolicyDefinition> policies) {
    /** Creates a TermsParams value. */
    public TermsParams {
        policies = ModelValues.immutableValue(policies);
    }

    /**
     * Current definition of a policy document, with its translations.
     * <p>
     * In JSON, the translations are not nested: every key of the policy object other than {@code version} is a language
     * code whose value is a translation.
     *
     * @param version      the version of the policy document, an opaque identifier
     * @param translations the translations of the document, keyed by language code, for example {@code en} or
     *                         {@code en-US} (some implementations use an underscore, such as {@code en_US})
     * @spec https://spec.matrix.org/v1.19/client-server-api/#terms-of-service-at-registration Terms of service at
     *       registration
     * @matrix.added v1.11
     */
    public record PolicyDefinition(String version, Map<String, PolicyTranslation> translations) {
        /** Creates a PolicyDefinition value. */
        public PolicyDefinition {
            translations = ModelValues.immutableValue(translations);
        }

    }

    /**
     * Policy document in one language.
     *
     * @param name the name of the document in that language
     * @param url  the link to the text of the document in that language, with the {@code https} or {@code http} scheme
     * @spec https://spec.matrix.org/v1.19/client-server-api/#terms-of-service-at-registration Terms of service at
     *       registration
     * @matrix.added v1.11
     */
    public record PolicyTranslation(String name, URI url) {
    }
}
