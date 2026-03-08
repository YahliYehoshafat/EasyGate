package com.example.easygate_001;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

/**
 * Represents a child entity in the database with a foreign key relationship to the GateDB entity.
 * The Children class stores information about a child's ID, device ID, name, and the associated gate ID.
 */
@Entity(foreignKeys = {
        @ForeignKey(entity = GateDB.class,
                parentColumns = "id",
                childColumns = "gateId",
                onDelete = ForeignKey.CASCADE)})
public class Children {

    /**
     * The unique ID of the child. This serves as the primary key.
     */
    @PrimaryKey(autoGenerate = false)
    public int id;

    /**
     * The device ID associated with the child.
     */
    @ColumnInfo(name = "deviceId")
    public String deviceId;

    /**
     * The name of the child.
     */
    @ColumnInfo(name = "name")
    public String name;

    /**
     * The ID of the gate associated with the child. This is a foreign key referring to the GateDB entity.
     */
    @ColumnInfo(name = "gateId")
    public int gateId;

    /**
     * Default constructor for the Children class.
     */
    public Children() {
    }

    /**
     * Constructs a new Children instance with the specified ID, device ID, name, and gate ID.
     *
     * @param id The unique ID of the child.
     * @param deviceId The device ID associated with the child.
     * @param name The name of the child.
     * @param gateId The ID of the gate associated with the child.
     */
    public Children(int id, String deviceId, String name, int gateId) {
        this.id = id;
        this.deviceId = deviceId;
        this.name = name;
        this.gateId = gateId;
    }
}
