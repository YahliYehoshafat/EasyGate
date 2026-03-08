package com.example.easygate_001;

import com.google.gson.annotations.SerializedName;

/**
 * Class representing properties of a user.
 */
public class UserProperties {
    /** Phone number of the user. */
    @SerializedName("phone")
    public String phone;

    /** Name of the user. */
    @SerializedName("name")
    public String name;

    /** Optional code associated with the user. */
    @SerializedName("code")
    public String code;

    /** Device ID for server validation */
    @SerializedName("app_device_id")
    public String appDeviceId;

    /**
     * Constructor for initializing UserProperties with phone and name.
     *
     * @param phone The phone number of the user.
     * @param name The name of the user.
     */
    public UserProperties(String phone, String name) {
        this.phone = phone;
        this.name = name;
    }

    /**
     * Constructor for initializing UserProperties with phone, name, and code.
     *
     * @param phone The phone number of the user.
     * @param name The name of the user.
     * @param code Optional code associated with the user.
     */
    public UserProperties(String phone, String name, String code) {
        this.phone = phone;
        this.name = name;
        this.code = code;
    }

    /**
     * Constructor for LOGIN - only phone number
     * Use this for /auth/login/light endpoint
     *
     * @param phone The phone number of the user.
     */
    public UserProperties(String phone) {
        this.phone = phone;
        // name, code, appDeviceId remain null - won't be sent
    }

    /**
     * Static method to create UserProperties with device ID
     *
     * @param phone The phone number of the user.
     * @param name The name of the user.
     * @param appDeviceId Unique device identifier
     * @return UserProperties instance with device ID
     */
    public static UserProperties withDeviceId(String phone, String name, String appDeviceId) {
        UserProperties props = new UserProperties(phone, name);
        props.appDeviceId = appDeviceId;
        return props;
    }

    /**
     * Static method for login - only phone
     * Use this for /auth/login/light
     *
     * @param phone The phone number of the user.
     * @return UserProperties with only phone set
     */
    public static UserProperties forLogin(String phone) {
        return new UserProperties(phone);
    }
}