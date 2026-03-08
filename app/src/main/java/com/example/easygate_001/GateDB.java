package com.example.easygate_001;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Entity class representing the GateDB table in the Room database.
 */
@Entity
public class GateDB {

    @PrimaryKey(autoGenerate = false)
    public int id; // Unique identifier for the gate

    @ColumnInfo(name = "name")
    public String name; // Name of the gate

    @ColumnInfo(name = "deviceId")
    public String deviceId; // Device ID of the gate

    @ColumnInfo(name = "deviceHw")
    public String deviceHw; // Hardware version of the device

    @ColumnInfo(name = "userTypeNew")
    public int userTypeNew; // New user type

    @ColumnInfo(name = "deviceTypeNew")
    public String deviceTypeNew; // New device type

    @ColumnInfo(name = "userType")
    public int userType; // User type

    @ColumnInfo(name = "deviceType")
    public String deviceType; // Device type

    @ColumnInfo(name = "isListening")
    public boolean isListening; // Whether the gate is currently listening

    @ColumnInfo(name = "hasLimits")
    public String hasLimits; // Indicates if the gate has limits; stored as a string because it can be null

    @ColumnInfo(name = "switchOn")
    public String switchOn; // Indicates if the switch is on; stored as a string because it can be null

    @ColumnInfo(name = "childrenId")
    public int childrenId; // Identifier for child gates, if any

    @ColumnInfo(name = "isBlocked")
    public boolean isBlocked; // Whether the gate is blocked for open for the user

    /**
     * Default constructor for GateDB.
     */
    public GateDB() {
    }

    /**
     * Parameterized constructor for GateDB.
     *
     * @param id             The unique identifier for the gate.
     * @param name           The name of the gate.
     * @param deviceId       The device ID of the gate.
     * @param deviceHw       The hardware version of the device.
     * @param userTypeNew    The new user type.
     * @param deviceTypeNew  The new device type.
     * @param userType       The user type.
     * @param deviceType     The device type.
     * @param isListening    Whether the gate is currently listening.
     * @param hasLimits      Indicates if the gate has limits; stored as a string because it can be null.
     * @param switchOn       Indicates if the switch is on; stored as a string because it can be null.
     * @param isBlocked      Whether the gate is blocked for open for the user.
     */
    public GateDB(int id, String name, String deviceId, String deviceHw, int userTypeNew,
                  String deviceTypeNew, int userType, String deviceType, boolean isListening,
                  String hasLimits, String switchOn, boolean isBlocked) {
        this.id = id;
        this.name = name;
        this.deviceId = deviceId;
        this.deviceHw = deviceHw;
        this.userTypeNew = userTypeNew;
        this.deviceTypeNew = deviceTypeNew;
        this.userType = userType;
        this.deviceType = deviceType;
        this.isListening = isListening;
        this.hasLimits = hasLimits;
        this.switchOn = switchOn;
        this.isBlocked = isBlocked;
    }
}
