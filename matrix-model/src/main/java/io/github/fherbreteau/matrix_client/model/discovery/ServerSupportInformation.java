package io.github.fherbreteau.matrix_client.model.discovery;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Contacts of the administrators of a homeserver, published at {@code /.well-known/matrix/support}. At least one of
 * {@code contacts} and {@code supportPage} is set.
 *
 * @param contacts    the contacts of the server administrators
 * @param supportPage the URL of a support page for users of the homeserver
 * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixsupport GET /.well-known/matrix/support
 */
public record ServerSupportInformation(List<Contact> contacts, URI supportPage) {
    /** Creates a ServerSupportInformation value. */
    public ServerSupportInformation {
        contacts = ModelValues.immutableValue(contacts);
    }

    /**
     * Way to contact an administrator of the homeserver. At least one of {@code emailAddress} and {@code matrixId} is
     * set.
     *
     * @param emailAddress the email address of the contact
     * @param matrixId     the Matrix user ID of the contact
     * @param role         the role of the contact, such as {@code m.role.admin} for general administration or
     *                         {@code m.role.security} for reporting security issues; other namespaced roles are allowed
     * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixsupport_response-200_contact Contact
     */
    public record Contact(EmailAddress emailAddress, UserId matrixId, String role) {

        /**
         * Creates a contact.
         *
         * @param emailAddress the email address of the contact, or {@code null}
         * @param matrixId     the Matrix user ID of the contact, or {@code null}
         * @param role         the role of the contact
         * @throws NullPointerException if {@code role} is {@code null}
         */
        public Contact {
            requireNonNull(role);
        }
    }
}