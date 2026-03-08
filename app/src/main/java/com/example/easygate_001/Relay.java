package com.example.easygate_001;

/**
 * Represents a Relay object.
 */
public class Relay {
    /**
     * The relay identifier.
     */
    public final String relay;

    /**
     * Constructor for creating a Relay object.
     *
     * @param relay The identifier for the relay.
     */
    public Relay(String relay) {
        this.relay = relay;
    }

    /**
     * Retrieves the relay identifier.
     *
     * @return The relay identifier.
     */
    public String getRelay() {
        return relay;
    }
}
