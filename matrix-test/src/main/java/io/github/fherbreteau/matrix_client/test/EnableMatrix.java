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
        MESSAGE("rc_message"), REGISTRATION("rc_registration"),
        REGISTRATION_TOKEN_VALIDITY("rc_registration_token_validity"), LOGIN_ADDRESS("rc_login.address"),
        LOGIN_ACCOUNT("rc_login.account"), LOGIN_FAILED_ATTEMPTS("rc_login.failed_attempts"),
        ADMIN_REDACTION("rc_admin_redaction"), JOINS_LOCAL("rc_joins.local"), JOINS_REMOTE("rc_joins.remote"),
        JOINS_PER_ROOM("rc_joins_per_room"), THREE_PID_VALIDATION("rc_3pid_validation"),
        INVITES_PER_ROOM("rc_invites.per_room"), INVITES_PER_USER("rc_invites.per_user"),
        INVITES_PER_ISSUER("rc_invites.per_issuer"), THIRD_PARTY_INVITE("rc_third_party_invite"),
        MEDIA_CREATE("rc_media_create"), PRESENCE_PER_USER("rc_presence.per_user"),
        DELAYED_EVENT_MANAGEMENT("rc_delayed_event_mgmt"), REPORTS("rc_reports"), ROOM_CREATION("rc_room_creation"),
        USER_DIRECTORY("rc_user_directory"), PROFILE("rc_profile");

        private final String yamlKey;

        RateLimitName(String yamlKey) {
            this.yamlKey = yamlKey;
        }

        public String yamlKey() {
            return yamlKey;
        }
    }

    /** A limit override; an omitted numeric field inherits its Synapse default. */
    @interface RateLimit {
        RateLimitName name();

        double perSecond() default -1;

        double burstCount() default -1;
    }

    /** Annotation representation of an application-service registration. */
    @interface ApplicationService {
        /** Returns the stable unique ID of this registration. */
        String id();

        /** Returns the application-service authentication token. */
        String asToken();

        /** Returns the homeserver authentication token. */
        String hsToken();

        /** Returns the localpart for the application-service sender user. */
        String senderLocalpart();

        /** Returns the user ID namespaces. */
        Namespace[] users() default {};

        /** Returns the room ID namespaces. */
        Namespace[] rooms() default {};

        /** Returns the room alias namespaces. */
        Namespace[] aliases() default {};

        /** Returns whether this application service is rate limited. */
        boolean rateLimited() default true;
    }

    /** A namespace regex and its exclusivity. */
    @interface Namespace {
        /** Returns the namespace regular expression. */
        String regex();

        /** Returns whether the namespace is exclusive to this application service. */
        boolean exclusive() default false;
    }
}
