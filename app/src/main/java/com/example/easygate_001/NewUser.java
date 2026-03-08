package com.example.easygate_001;

import java.util.ArrayList;

/**
 * Represents a new user object with basic information.
 */
public class NewUser {
    /**
     * The phone number of the new user.
     */
    public String phone;

    /**
     * The name of the new user.
     */
    public String name;

    /**
     * The type of user (e.g., admin, regular user).
     */
    public int userType;

    /**
     * Constructs a new user object with the specified details.
     *
     * @param phone    The phone number of the new user.
     * @param name     The name of the new user.
     * @param userType The type of user (e.g., admin, regular user).
     */
    public NewUser(String phone, String name, int userType) {
        this.phone = phone;
        this.name = name;
        this.userType = userType;
    }
}
