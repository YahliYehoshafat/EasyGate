package com.example.easygate_001;

import com.google.gson.annotations.SerializedName;

/**
 * Model class representing a single gate history log entry
 * ✅ UPDATED: Added openType field for displaying images
 */
public class GateHistoryLog {
    private String name;
    private String phone;
    private String date;
    private int action;

    // ✅ NEW: Field for open type (telephone_open, touch_open, schedule_open)
    @SerializedName("open_type")
    private String openType;

    // Default constructor for Gson
    public GateHistoryLog() {
    }

    // Constructor
    public GateHistoryLog(String name, String phone, String date, int action) {
        this.name = name;
        this.phone = phone;
        this.date = date;
        this.action = action;
    }

    // ✅ NEW: Constructor with openType
    public GateHistoryLog(String name, String phone, String date, int action, String openType) {
        this.name = name;
        this.phone = phone;
        this.date = date;
        this.action = action;
        this.openType = openType;
    }

    // Getters
    public String getName() {
        return name != null ? name : "";
    }

    public String getPhone() {
        return phone != null ? phone : "";
    }

    public String getDate() {
        return date != null ? date : "";
    }

    public int getAction() {
        return action;
    }

    // ✅ NEW: Getter for openType
    public String getOpenType() {
        return openType;
    }

    // Setters for Gson
    public void setName(String name) {
        this.name = name;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public void setAction(int action) {
        this.action = action;
    }

    // ✅ NEW: Setter for openType
    public void setOpenType(String openType) {
        this.openType = openType;
    }

    /**
     * Get human-readable action string
     * @return Action description in Hebrew
     */
    public String getActionString() {
        switch (action) {
            case 1:
                return "Manual open";
            case 2:
                return "Remote open";
            case 3:
                return "Automatic open (BLE)";
            case 4:
                return "Failed open attempt";
            default:
                return "Unknown action";
        }
    }

    /**
     * Get color resource for action type
     * @return Color resource ID
     */
    public int getActionColor() {
        switch (action) {
            case 1:
                return android.R.color.holo_blue_dark; // Manual - Blue
            case 2:
                return android.R.color.holo_orange_dark; // Remote - Orange
            case 3:
                return android.R.color.holo_green_dark; // BLE - Green
            case 4:
                return android.R.color.holo_red_dark; // Failed - Red
            default:
                return android.R.color.darker_gray;
        }
    }
}