package com.example.easygate_001;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

/**
 * Data Access Object (DAO) for managing Relays entities in the database.
 */
@Dao
public interface RelaysDao {

    /**
     * Updates an existing relay in the database.
     *
     * @param relays The relay object to update.
     */
    @Update
    void updateRelays(Relays relays);

    /**
     * Inserts or replaces a relay in the database.
     *
     * @param relays The relay object to insert or replace.
     */
    @Insert (onConflict = OnConflictStrategy.REPLACE)
    void insertRelays(Relays relays);


    /**
     * Retrieves a relay from the database based on its identifier.
     *
     * @param gateId The identifier of the relay to retrieve.
     * @return LiveData containing the retrieved relay object.
     */
    @Query("select * From relays where gateId like :gateId")
    LiveData<Relays> getRelay(int gateId);

    @Query("select * From relays")
    LiveData<Relays> getAllRelay();
}
