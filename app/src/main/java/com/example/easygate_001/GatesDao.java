package com.example.easygate_001;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.Upsert;

import java.util.List;

/**
 * Data Access Object (DAO) interface for accessing the GateDB database.
 */
@Dao
public interface GatesDao {

    /**
     * Updates a gate entry in the database.
     *
     * @param gateDB The gate entry to be updated.
     */
    @Update
    void updateGates(GateDB gateDB);

    /**
     * Inserts a gate entry into the database.
     *
     * @param gateDB The gate entry to be inserted.
     * @return The row ID of the newly inserted gate entry.
     */
    @Upsert
    long insertGates(GateDB gateDB);

    /**
     * Retrieves a gate entry from the database by device ID.
     *
     * @param deviceId The device ID of the gate to be retrieved.
     * @return A LiveData object containing the gate entry.
     */
    @Query("SELECT * FROM GateDB WHERE deviceId LIKE :deviceId")
    LiveData<GateDB> getGate(String deviceId);

    /**
     * Retrieves all gate entries from the database.
     *
     * @return A LiveData object containing a list of all gate entries.
     */
    @Query("SELECT * FROM GateDB")
    LiveData<List<GateDB>> getAllGates();

    /**
     * Updates the name of a gate entry in the database by device ID.
     *
     * @param name The new name of the gate.
     * @param deviceId The device ID of the gate to be updated.
     */
    @Query("UPDATE GateDB SET name=:name WHERE deviceId LIKE :deviceId")
    void updateName(String name, String deviceId);
}
