package io.github.fherbreteau.matrix_client.model.thirdparty;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Metadata of a third-party protocol bridged by the homeserver, with the fields used to look up users and locations on
 * it. {@code GET /thirdparty/protocols} returns these objects in a map keyed by protocol name.
 *
 * @param userFields     the fields that identify a third-party user, ordered from the broadest grouping to the
 *                           narrowest, such as the network before the nickname
 * @param locationFields the fields that identify a third-party location, ordered from the broadest grouping to the
 *                           narrowest, such as the network before the channel
 * @param icon           the content URI of an icon representing the protocol
 * @param fieldTypes     the definitions of the fields listed in {@code userFields} and {@code locationFields}, keyed by
 *                           field name; empty if no field is defined
 * @param instances      the independent instances of configuration of the protocol, such as the different networks of
 *                           an IRC bridge
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyprotocols GET
 *       /_matrix/client/v3/thirdparty/protocols
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyprotocolprotocol GET
 *       /_matrix/client/v3/thirdparty/protocol/{protocol}
 */
public record Protocol(List<String> userFields, List<String> locationFields, URI icon,
        Map<String, FieldType> fieldTypes, List<ProtocolInstance> instances) {

    /**
     * Creates the metadata of a third-party protocol.
     *
     * @param userFields     the fields that identify a third-party user
     * @param locationFields the fields that identify a third-party location
     * @param icon           the content URI of an icon representing the protocol
     * @param fieldTypes     the definitions of the fields, keyed by field name
     * @param instances      the instances of configuration of the protocol
     * @throws NullPointerException if any argument is {@code null}
     */
    public Protocol {
        userFields = ModelValues.immutableValue(userFields);
        locationFields = ModelValues.immutableValue(locationFields);
        fieldTypes = ModelValues.immutableValue(fieldTypes);
        instances = ModelValues.immutableValue(instances);

        requireNonNull(userFields);
        requireNonNull(locationFields);
        requireNonNull(icon);
        requireNonNull(fieldTypes);
        requireNonNull(instances);
    }

    /**
     * Definition of the valid values of a third-party lookup field.
     *
     * @param regexp      a regular expression that validates the value of the field, possibly coarse since the
     *                        application service may apply additional validation
     * @param placeholder a valid example of the value of the field
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyprotocolprotocol_response-200_field-type
     *       Third-party protocol Field Type
     */
    public record FieldType(String regexp, String placeholder) {

        /**
         * Creates a field definition.
         *
         * @param regexp      a regular expression that validates the value of the field
         * @param placeholder a valid example of the value of the field
         * @throws NullPointerException if {@code regexp} or {@code placeholder} is {@code null}
         */
        public FieldType {
            requireNonNull(regexp);
            requireNonNull(placeholder);
        }
    }

    /**
     * Independent instance of configuration of a third-party protocol, such as one network of an IRC bridge.
     *
     * @param desc       a human-readable description of the instance, such as its name
     * @param icon       the content URI of an icon representing the instance, which overrides the icon of the protocol;
     *                       {@code null} if none
     * @param fields     the preset values of the lookup fields that the client may use to search this instance
     * @param networkId  the identifier of the instance, unique across all instances
     * @param instanceId the identifier of the instance on the homeserver, to use as {@code third_party_instance_id}
     *                       when searching the published room directory; {@code null} if the server does not provide it
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3thirdpartyprotocolprotocol GET
     *       /_matrix/client/v3/thirdparty/protocol/{protocol}
     */
    public record ProtocolInstance(String desc, URI icon, Map<String, Object> fields, String networkId,
            String instanceId) {

        /**
         * Creates a protocol instance.
         *
         * @param desc       a human-readable description of the instance
         * @param icon       the content URI of an icon representing the instance
         * @param fields     the preset values of the lookup fields
         * @param networkId  the identifier of the instance, unique across all instances
         * @param instanceId the identifier of the instance on the homeserver
         * @throws NullPointerException if {@code desc}, {@code fields} or {@code networkId} is {@code null}
         */
        public ProtocolInstance {
            fields = ModelValues.immutableValue(fields);

            requireNonNull(desc);
            requireNonNull(fields);
            requireNonNull(networkId);
        }
    }
}
