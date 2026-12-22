package io.github.fherbreteau.matrix_client.model.events.account;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.identity_server} global account data event, which holds the identity server the user prefers,
 * or the preference not to use any.
 * <p>
 * An absent {@code base_url} and a {@code base_url} set to JSON {@code null} have different meanings: when it is absent
 * (or when the event does not exist), the client uses the identity server it would use by default, if any; when it is
 * {@code null}, the user does not want to use an identity server and the client disables all related functionality.
 *
 * @param baseUrl         the preference of the user: a {@link BaseUrl.Url} for the identity server to use, a
 *                            {@link BaseUrl.NoIdentityServer} when the user does not want any; {@code null} if the key
 *                            is absent, meaning that the client uses its default identity server
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#midentity_server m.identity_server
 * @spec https://spec.matrix.org/v1.19/client-server-api/#notes-on-identity-servers Notes on identity servers
 */
public record IdentityServer(BaseUrl baseUrl, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a IdentityServer value. */
    public IdentityServer {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.identity_server";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, IdentityServer.class);
    }

    /**
     * Returns the event type of this content.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }

    /**
     * Value of the {@code base_url} key, which is either a URL (a JSON string) or JSON {@code null}. Each
     * implementation holds one JSON type.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#midentity_server m.identity_server
     */
    public sealed interface BaseUrl permits BaseUrl.Url, BaseUrl.NoIdentityServer {

        /**
         * URL of the identity server the user prefers to use, similar to the {@code base_url} of the identity server in
         * the {@code .well-known/matrix/client} discovery information.
         *
         * @param value the URL of the identity server; never {@code null}
         */
        record Url(URI value) implements BaseUrl {

            /**
             * Creates an identity server URL.
             *
             * @param value the URL of the identity server
             * @throws NullPointerException if {@code value} is {@code null}
             */
            public Url {
                requireNonNull(value);
            }
        }

        /**
         * JSON {@code null}, written explicitly: the user does not want to use an identity server. It is different from
         * an absent key, which is a {@code null} reference in {@link IdentityServer#baseUrl()}.
         */
        record NoIdentityServer() implements BaseUrl {
        }
    }
}
