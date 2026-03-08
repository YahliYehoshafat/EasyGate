package com.example.easygate_001;

/**
 * Represents a User entity with various properties.
 */
public class Users {
    /** Unique identifier of the user. */
    public final String id;

    /** Name of the user. */
    public final String name;

    /** Alias or nickname of the user. */
    public final String alias;

    /** Phone number of the user. */
    public final String phone;

    /** Indicates if the user's phone number is verified. */
    public final boolean phone_verified;

    /** Indicates if an SMS has been sent to the user. */
    public final boolean sent_sms;

    /** Last gate opened by the user. */
    public final String opened_gate;

    /** Timestamp of the last access by the user. */
    public final String last_access;

    /** New user type indicator for the user. */
    public final int user_type_new;

    /**
     * Constructor for initializing Users with all properties.
     *
     * @param id Unique identifier of the user.
     * @param name Name of the user.
     * @param alias Alias or nickname of the user.
     * @param phone Phone number of the user.
     * @param phone_verified Indicates if the user's phone number is verified.
     * @param sent_sms Indicates if an SMS has been sent to the user.
     * @param opened_gate Last gate opened by the user.
     * @param last_access Timestamp of the last access by the user.
     * @param user_type_new New user type indicator for the user.
     */
    public Users(String id, String name, String alias, String phone, boolean phone_verified, boolean sent_sms, String opened_gate, String last_access, int user_type_new) {
        this.id = id;
        this.name = name;
        this.alias = alias;
        this.phone = phone;
        this.phone_verified = phone_verified;
        this.sent_sms = sent_sms;
        this.opened_gate = opened_gate;
        this.last_access = last_access;
        this.user_type_new = user_type_new;
    }

    /**
     * Retrieves the unique identifier of the user.
     *
     * @return The user's identifier.
     */
    public String getId() {
        return id;
    }

    /**
     * Retrieves the name of the user.
     *
     * @return The user's name.
     */
    public String getName() {
        return name;
    }

    /**
     * Retrieves the alias or nickname of the user.
     *
     * @return The user's alias or nickname.
     */
    public String getAlias() {
        return alias;
    }

    /**
     * Retrieves the phone number of the user.
     *
     * @return The user's phone number.
     */
    public String getPhone() {
        return phone;
    }

    /**
     * Checks if the user's phone number is verified.
     *
     * @return true if the phone number is verified, otherwise false.
     */
    public boolean isPhone_verified() {
        return phone_verified;
    }

    /**
     * Checks if an SMS has been sent to the user.
     *
     * @return true if an SMS has been sent, otherwise false.
     */
    public boolean isSent_sms() {
        return sent_sms;
    }

    /**
     * Retrieves the last gate opened by the user.
     *
     * @return The last gate opened by the user.
     */
    public String getOpened_gate() {
        return opened_gate;
    }

    /**
     * Retrieves the timestamp of the last access by the user.
     *
     * @return The timestamp of the last access.
     */
    public String getLast_access() {
        return last_access;
    }

    /**
     * Retrieves the new user type indicator for the user.
     *
     * @return The user's new user type.
     */
    public int getUser_type_new() {
        return user_type_new;
    }
}
