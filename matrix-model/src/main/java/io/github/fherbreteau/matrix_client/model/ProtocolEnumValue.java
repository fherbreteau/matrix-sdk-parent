package io.github.fherbreteau.matrix_client.model;

/** A closed model enumeration with its exact Matrix protocol token. */
public interface ProtocolEnumValue {

    /**
     * Returns the exact protocol token represented by this value.
     *
     * @return the stable wire token
     */
    String wireValue();
}
