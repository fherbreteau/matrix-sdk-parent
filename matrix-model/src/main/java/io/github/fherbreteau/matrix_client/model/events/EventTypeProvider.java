package io.github.fherbreteau.matrix_client.model.events;

import java.util.ServiceLoader;

/**
 * Contributes event type and discriminator mappings to an event mapper. Providers are discovered with
 * {@link ServiceLoader}.
 */
public interface EventTypeProvider {

    /**
     * Registers this provider's event mappings.
     *
     * @param register event registry receiving the mappings
     */
    void register(EventRegister register);
}
