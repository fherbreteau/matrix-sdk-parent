package io.github.fherbreteau.matrix_client.test;

import java.util.List;
import java.util.Objects;

/**
 * Immutable application-service registration used to configure a test homeserver.
 *
 * @param id              stable unique registration identifier
 * @param asToken         application-service authentication token
 * @param hsToken         homeserver authentication token
 * @param senderLocalpart localpart of the application-service sender user
 * @param users           user ID namespaces claimed by the application service
 * @param rooms           room ID namespaces claimed by the application service
 * @param aliases         room alias namespaces claimed by the application service
 * @param rateLimited     whether the homeserver rate-limits this application service
 */
public record ApplicationServiceRegistration(String id, String asToken, String hsToken, String senderLocalpart,
        List<Namespace> users, List<Namespace> rooms, List<Namespace> aliases, boolean rateLimited) {

    /** Creates a validated application-service registration. */
    public ApplicationServiceRegistration {
        requireNonBlank(id, "id");
        requireNonBlank(asToken, "asToken");
        requireNonBlank(hsToken, "hsToken");
        requireNonBlank(senderLocalpart, "senderLocalpart");
        Objects.requireNonNull(users, "users");
        Objects.requireNonNull(rooms, "rooms");
        Objects.requireNonNull(aliases, "aliases");
        users = List.copyOf(Objects.requireNonNull(users, "users"));
        rooms = List.copyOf(Objects.requireNonNull(rooms, "rooms"));
        aliases = List.copyOf(Objects.requireNonNull(aliases, "aliases"));
    }

    private static String requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }

    /**
     * A namespace regex and whether it is exclusive to this application service.
     *
     * @param regex     regular expression matching namespace identifiers
     * @param exclusive whether identifiers matching the expression are reserved to this application service
     */
    public record Namespace(String regex, boolean exclusive) {
        /** Creates a namespace entry. */
        public Namespace {
            requireNonBlank(regex, "regex");
        }
    }
}
