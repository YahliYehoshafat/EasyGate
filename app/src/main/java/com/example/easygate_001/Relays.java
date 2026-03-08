package com.example.easygate_001;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

/**
 * Represents a Relay entity in the database, associated with a gate.
 */
@Entity(foreignKeys = {
        @ForeignKey(entity = GateDB.class,
                parentColumns = "id",
                childColumns = "gateId",
                onDelete = ForeignKey.CASCADE)})
public class Relays {
    /**
     * The identifier for the relay.
     */
    @PrimaryKey(autoGenerate = false)
    public int relay;

    /**
     * The identifier of the gate to which this relay belongs.
     */
    @ColumnInfo(name = "gateId")
    public int gateId;

    /**
     * The delay time for the relay operation.
     */
    @ColumnInfo(name = "delay")
    public int delay;

    /**
     * The type of the relay.
     */
    @ColumnInfo(name = "type")
    public String type;

    /**
     * Default constructor for creating a Relays object.
     */
    public Relays() {
    }

    /**
     * Constructor for creating a Relays object with specified parameters.
     *
     * @param relay  The identifier for the relay.
     * @param gateId The identifier of the gate to which this relay belongs.
     * @param delay  The delay time for the relay operation.
     * @param type   The type of the relay.
     */
    public Relays(int relay, int gateId, int delay, String type) {
        this.relay = relay;
        this.gateId = gateId;
        this.delay = delay;
        this.type = type;
    }
}
