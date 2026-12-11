package io.github.fherbreteau.matrix_client.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.ExtendWith;

/** Enables a Synapse homeserver for a JUnit test class. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(MatrixServerExtension.class)
public @interface EnableMatrix {

    /**
     * The exact Docker image reference to use for Synapse. Use a pinned version tag.
     *
     * @return the Synapse Docker image reference
     */
    String image();

    /**
     * Whether refresh-token-based sessions are enabled.
     *
     * @return {@code true} to enable refresh tokens
     */
    boolean refreshTokens() default false;

    /**
     * Whether users can register without an application service.
     *
     * @return {@code true} to enable user registration
     */
    boolean userRegistration() default false;

    /**
     * Whether Synapse's media repository is enabled.
     *
     * @return {@code true} to enable the media repository
     */
    boolean mediaRepository() default true;

    /**
     * Independent overrides for Synapse client rate limits. Unspecified entries use Synapse defaults.
     *
     * @return the configured rate-limit overrides
     */
    RateLimit[] rateLimits() default {};

    /**
     * Application-service registrations for this homeserver.
     *
     * @return registration specifications
     */
    ApplicationService[] applicationServices() default {};

    /**
     * Whether room invitations to local users are restricted to server administrators.
     *
     * @return {@code true} to enable Synapse's {@code block_non_admin_invites} setting
     */
    boolean adminsOnlyInvitations() default false;

    /**
     * Enables the synapse-integration Maven profile for this test class.
     *
     * @return {@code true} when the extension should be active (default)
     */
    boolean enabled() default true;

    /**
     * Whether the test account is a server administrator.
     *
     * @return {@code true} to create an administrator account
     */
    boolean testUserAdmin() default false;

    /**
     * The localpart for the test account. A random localpart is generated when empty.
     *
     * @return test account localpart or an empty string to generate one
     */
    String testUserLocalpart() default "";

    /**
     * The password for the test account. A random password is generated when empty.
     *
     * @return test account password or an empty string to generate one
     */
    String testUserPassword() default "";

    /** A supported Synapse rate-limit setting. */
    enum RateLimitName {
        /** Limits ordinary message events. */
        MESSAGE("rc_message"),
        /** Limits user registrations. */
        REGISTRATION("rc_registration"),
        /** Limits registration-token validity operations. */
        REGISTRATION_TOKEN_VALIDITY("rc_registration_token_validity"),
        /** Limits logins by client address. */
        LOGIN_ADDRESS("rc_login.address"),
        /** Limits logins by account. */
        LOGIN_ACCOUNT("rc_login.account"),
        /** Limits failed login attempts. */
        LOGIN_FAILED_ATTEMPTS("rc_login.failed_attempts"),
        /** Limits administrator redactions. */
        ADMIN_REDACTION("rc_admin_redaction"),
        /** Limits joins to local rooms. */
        JOINS_LOCAL("rc_joins.local"),
        /** Limits joins to remote rooms. */
        JOINS_REMOTE("rc_joins.remote"),
        /** Limits joins to a single room. */
        JOINS_PER_ROOM("rc_joins_per_room"),
        /** Limits third-party identifier validation. */
        THREE_PID_VALIDATION("rc_3pid_validation"),
        /** Limits invitations per room. */
        INVITES_PER_ROOM("rc_invites.per_room"),
        /** Limits invitations per user. */
        INVITES_PER_USER("rc_invites.per_user"),
        /** Limits invitations per issuer. */
        INVITES_PER_ISSUER("rc_invites.per_issuer"),
        /** Limits third-party invitations. */
        THIRD_PARTY_INVITE("rc_third_party_invite"),
        /** Limits media creation requests. */
        MEDIA_CREATE("rc_media_create"),
        /** Limits presence updates per user. */
        PRESENCE_PER_USER("rc_presence.per_user"),
        /** Limits delayed-event management operations. */
        DELAYED_EVENT_MANAGEMENT("rc_delayed_event_mgmt"),
        /** Limits event reports. */
        REPORTS("rc_reports"),
        /** Limits room creation. */
        ROOM_CREATION("rc_room_creation"),
        /** Limits user-directory requests. */
        USER_DIRECTORY("rc_user_directory"),
        /** Limits profile requests. */
        PROFILE("rc_profile");

        private final String yamlKey;

        RateLimitName(String yamlKey) {
            this.yamlKey = yamlKey;
        }

        /**
         * Returns the corresponding Synapse configuration key.
         *
         * @return the configuration key used in Synapse YAML
         */
        public String yamlKey() {
            return yamlKey;
        }
    }

    /** A limit override; an omitted numeric field inherits its Synapse default. */
    @interface RateLimit {
        /**
         * Selects the Synapse rate-limit setting to override.
         *
         * @return the setting name
         */
        RateLimitName name();

        /**
         * Returns the sustained request rate, or a negative value to keep the default.
         *
         * @return the per-second rate override
         */
        double perSecond() default -1;

        /**
         * Returns the burst capacity, or a negative value to keep the default.
         *
         * @return the burst-count override
         */
        double burstCount() default -1;
    }

    /** Annotation representation of an application-service registration. */
    @interface ApplicationService {
        /**
         * Returns the stable unique ID of this registration.
         *
         * @return the registration ID
         */
        String id();

        /**
         * Returns the application-service authentication token.
         *
         * @return the application-service token
         */
        String asToken();

        /**
         * Returns the homeserver authentication token.
         *
         * @return the homeserver token
         */
        String hsToken();

        /**
         * Returns the localpart for the application-service sender user.
         *
         * @return the sender localpart
         */
        String senderLocalpart();

        /**
         * Returns the user ID namespaces.
         *
         * @return user ID namespace patterns
         */
        Namespace[] users() default {};

        /**
         * Returns the room ID namespaces.
         *
         * @return room ID namespace patterns
         */
        Namespace[] rooms() default {};

        /**
         * Returns the room alias namespaces.
         *
         * @return room alias namespace patterns
         */
        Namespace[] aliases() default {};

        /**
         * Returns whether this application service is rate limited.
         *
         * @return {@code true} if the homeserver rate-limits the service
         */
        boolean rateLimited() default true;
    }

    /** A namespace regex and its exclusivity. */
    @interface Namespace {
        /**
         * Returns the namespace regular expression.
         *
         * @return regular expression matching the namespace identifiers
         */
        String regex();

        /**
         * Returns whether the namespace is exclusive to this application service.
         *
         * @return {@code true} if matching identifiers are reserved to this service
         */
        boolean exclusive() default false;
    }
}
