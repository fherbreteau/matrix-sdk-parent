package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.DEBUG;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Logs, once per kind and value, the values of open sets that the SDK does not know. The value itself is kept by the
 * caller.
 */
final class UnknownValues {

    /** Other users control some of these values, so the memory of the logged ones is bounded. */
    static final int LIMIT = 1000;

    private static final System.Logger LOGGER = System.getLogger(UnknownValues.class.getName());

    private static final Set<String> ERROR_CODES = Set.of("M_APPSERVICE_LOGIN_UNSUPPORTED", "M_BAD_ALIAS", "M_BAD_JSON",
            "M_BAD_STATE", "M_BAD_STATUS", "M_CANNOT_LEAVE_SERVER_NOTICE_ROOM", "M_CANNOT_OVERWRITE_MEDIA",
            "M_CAPTCHA_INVALID", "M_CAPTCHA_NEEDED", "M_CONNECTION_FAILED", "M_CONNECTION_TIMEOUT",
            "M_DUPLICATE_ANNOTATION", "M_EXCLUSIVE", "M_FORBIDDEN", "M_GUEST_ACCESS_FORBIDDEN",
            "M_INCOMPATIBLE_ROOM_VERSION", "M_INVALID_PARAM", "M_INVALID_ROOM_STATE", "M_INVALID_USERNAME",
            "M_INVITE_BLOCKED", "M_KEY_TOO_LARGE", "M_LIMIT_EXCEEDED", "M_MISSING_PARAM", "M_MISSING_TOKEN",
            "M_NOT_FOUND", "M_NOT_JSON", "M_NOT_YET_UPLOADED", "M_PROFILE_TOO_LARGE", "M_RESOURCE_LIMIT_EXCEEDED",
            "M_ROOM_IN_USE", "M_SERVER_NOT_TRUSTED", "M_THREEPID_AUTH_FAILED", "M_THREEPID_DENIED", "M_THREEPID_IN_USE",
            "M_THREEPID_MEDIUM_NOT_SUPPORTED", "M_THREEPID_NOT_FOUND", "M_TOO_LARGE", "M_UNABLE_TO_AUTHORISE_JOIN",
            "M_UNABLE_TO_GRANT_JOIN", "M_UNAUTHORIZED", "M_UNKNOWN", "M_UNKNOWN_DEVICE", "M_UNKNOWN_TOKEN",
            "M_UNRECOGNIZED", "M_UNSUPPORTED_ROOM_VERSION", "M_URL_NOT_SET", "M_USER_DEACTIVATED", "M_USER_IN_USE",
            "M_USER_LIMIT_EXCEEDED", "M_USER_LOCKED", "M_USER_SUSPENDED", "M_WEAK_PASSWORD",
            "M_WRONG_ROOM_KEYS_VERSION");

    private static final Set<String> LOGIN_TYPES = Set.of("m.login.password", "m.login.token", "m.login.sso",
            "m.login.application_service");

    private static final Set<String> ROOM_VERSIONS = Set.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11",
            "12");

    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    private UnknownValues() {
    }

    /** For tests only: forgets the logged values, which are shared by the whole JVM. */
    static void forgetAll() {
        LOGGED.clear();
    }

    static void errorCode(String value) {
        unlessKnown(ERROR_CODES, "error code", value);
    }

    static void loginType(String value) {
        unlessKnown(LOGIN_TYPES, "login type", value);
    }

    static void roomVersion(String value) {
        unlessKnown(ROOM_VERSIONS, "room version", value);
    }

    private static void unlessKnown(Set<String> known, String kind, String value) {
        if (value != null && !known.contains(value)) {
            log(kind, value);
        }
    }

    /**
     * Logs a value already known to be unknown, unless it was logged before or the limit is reached.
     */
    static void log(String kind, String value) {
        if (value == null) {
            return;
        }
        // The size check is not atomic with the insertion: concurrent calls may exceed the limit by a few entries.
        if (LOGGED.size() < LIMIT && LOGGED.add(kind + '\u0000' + value)) {
            LOGGER.log(DEBUG, "Unknown {0}: {1}", kind, value);
        }
    }
}
