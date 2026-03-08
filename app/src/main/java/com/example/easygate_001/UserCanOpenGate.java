package com.example.easygate_001;

/**
 * Represents whether a user is within the permissible limits to open a gate.
 */
public class UserCanOpenGate {
    final public boolean isWithinLimits; // Indicates if the user is within permissible limits to open the gate

    /**
     * Constructor for creating a UserCanOpenGate object.
     *
     * @param isWithinLimits Boolean flag indicating if the user is within permissible limits.
     */
    public UserCanOpenGate(boolean isWithinLimits) {
        this.isWithinLimits = isWithinLimits;
    }
}
