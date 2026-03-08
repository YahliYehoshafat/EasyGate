package com.example.easygate_001;

import java.util.ArrayList;

/**
 * Represents a Gate object containing various properties and lists of relays and children.
 */
public class Gate {

    /**
     * The name of the gate.
     */
    public final String name;

    /**
     * The ID of the gate.
     */
    public final int id;

    /**
     * The device ID associated with the gate.
     */
    public final String device_id;

    /**
     * The hardware type of the device associated with the gate.
     */
    public final String device_hw;

    /**
     * List of relays associated with the gate.
     */
    public final ArrayList<relays> relays;

    /**
     * List of children associated with the gate.
     */
    public final ArrayList<children> children;

    /**
     * New user type for the gate.
     */
    public final int user_type_new;

    /**
     * New device type for the gate.
     */
    public final String device_type_new;

    /**
     * User type for the gate.
     */
    public final int user_type;

    /**
     * Device type for the gate.
     */
    public final String device_type;

    /**
     * Flag indicating if the gate is listening.
     */
    public final boolean is_listening;

    /**
     * Flag indicating if the gate has limits.
     */
    public final boolean has_limits;

    /**
     * Flag indicating if the gate switch is on.
     */
    public final boolean switch_on;

    /**
     * Flag indicating if the gate is blocked for open for the user.
     */
    public final boolean is_blocked;

    /**
     * Constructor to initialize a Gate object with all properties.
     *
     * @param name The name of the gate.
     * @param id The ID of the gate.
     * @param device_id The device ID associated with the gate.
     * @param device_hw The hardware type of the device associated with the gate.
     * @param relays List of relays associated with the gate.
     * @param children List of children associated with the gate.
     * @param user_type_new New user type for the gate.
     * @param device_type_new New device type for the gate.
     * @param user_type User type for the gate.
     * @param device_type Device type for the gate.
     * @param is_listening Flag indicating if the gate is listening.
     * @param has_limits Flag indicating if the gate has limits.
     * @param switch_on Flag indicating if the gate switch is on.
     * @param is_blocked Flag indicating if the gate is blocked for open for the user.
     */
    public Gate(String name, int id, String device_id, String device_hw, ArrayList<relays> relays, ArrayList<children> children, int user_type_new, String device_type_new, int user_type, String device_type, boolean is_listening, boolean has_limits, boolean switch_on, boolean is_blocked) {
        this.name = name;
        this.id = id;
        this.device_id = device_id;
        this.device_hw = device_hw;
        this.relays = relays;
        this.children = children;
        this.user_type_new = user_type_new;
        this.device_type_new = device_type_new;
        this.user_type = user_type;
        this.device_type = device_type;
        this.is_listening = is_listening;
        this.has_limits = has_limits;
        this.switch_on = switch_on;
        this.is_blocked = is_blocked;
    }

    /**
     * Retrieves the device ID associated with the gate.
     *
     * @return The device ID of the gate.
     */
    public String getDevice_id() {
        return device_id;
    }

    /**
     * Retrieves the hardware type of the device associated with the gate.
     *
     * @return The hardware type of the gate's device.
     */
    public String getDevice_hw() {
        return device_hw;
    }

    /**
     * Retrieves the list of relays associated with the gate.
     *
     * @return List of relays belonging to the gate.
     */
    public ArrayList<relays> getRelays() {
        return relays;
    }

    /**
     * Retrieves the list of children associated with the gate.
     *
     * @return List of children associated with the gate.
     */
    public ArrayList<children> getChildren() {
        return children;
    }

    /**
     * Retrieves the new user type for the gate.
     *
     * @return The new user type of the gate.
     */
    public int getUser_type_new() {
        return user_type_new;
    }

    /**
     * Retrieves the new device type for the gate.
     *
     * @return The new device type of the gate.
     */
    public String getDevice_type_new() {
        return device_type_new;
    }

    /**
     * Retrieves the user type for the gate.
     *
     * @return The user type of the gate.
     */
    public int getUser_type() {
        return user_type;
    }

    /**
     * Retrieves the device type for the gate.
     *
     * @return The device type of the gate.
     */
    public String getDevice_type() {
        return device_type;
    }

    /**
     * Checks if the gate is listening.
     *
     * @return True if the gate is listening, false otherwise.
     */
    public boolean isIs_listening() {
        return is_listening;
    }

    /**
     * Checks if the gate has limits.
     *
     * @return True if the gate has limits, false otherwise.
     */
    public boolean isHas_limits() {
        return has_limits;
    }

    /**
     * Checks if the gate switch is on.
     *
     * @return True if the gate switch is on, false otherwise.
     */
    public boolean isSwitch_on() {
        return switch_on;
    }

    /**
     * Checks if the gate is blocked for open for the user.
     *
     * @return True if the gate is blocked, false otherwise.
     */
    public boolean isIs_blocked() {
        return is_blocked;
    }

    /**
     * Retrieves the name of the gate.
     *
     * @return The name of the gate.
     */
    public String getName() {
        return name;
    }

    /**
     * Retrieves the ID of the gate.
     *
     * @return The ID of the gate.
     */
    public int getId() {
        return id;
    }

    /**
     * Represents a relay associated with the gate.
     */
    public class relays {
        private int relay;
        private int delay;
        private String type;


        /**
         * Constructor to initialize a relay associated with the gate.
         *
         * @param relay The relay number.
         * @param delay The delay associated with the relay.
         * @param type The type of the relay.
         */
        public relays(int relay, int delay, String type) {
            this.relay = relay;
            this.delay = delay;
            this.type = type;
        }

        /**
         * Retrieves the relay number.
         *
         * @return The relay number.
         */
        public int getRelay() {
            return relay;
        }

        /**
         * Retrieves the delay associated with the relay.
         *
         * @return The delay of the relay.
         */
        public int getDelay() {
            return delay;
        }

        /**
         * Retrieves the type of the relay.
         *
         * @return The type of the relay.
         */
        public String getType() {
            return type;
        }
    }

    /**
     * Represents a child associated with the gate.
     */
    public class children {
        private int id;
        private String device_id;
        private String name;

        /**
         * Constructor to initialize a child associated with the gate.
         *
         * @param id The ID of the child.
         * @param device_id The device ID associated with the child.
         * @param name The name of the child.
         */
        public children(int id, String device_id, String name) {
            this.id = id;
            this.device_id = device_id;
            this.name = name;
        }

        /**
         * Default constructor for a child.
         */
        public children() {
        }

        /**
         * Retrieves the ID of the child.
         *
         * @return The ID of the child.
         */
        public int getId() {
            return id;
        }

        /**
         * Retrieves the device ID associated with the child.
         *
         * @return The device ID of the child.
         */
        public String getDevice_id() {
            return device_id;
        }

        /**
         * Retrieves the name of the child.
         *
         * @return The name of the child.
         */
        public String getName() {
            return name;
        }
    }
}
