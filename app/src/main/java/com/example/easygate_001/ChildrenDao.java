package com.example.easygate_001;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

/**
 * Data Access Object (DAO) for interacting with the Children entity in the database.
 * Provides methods to update, insert, and retrieve Children objects.
 */
@Dao
public interface ChildrenDao {

    /**
     * Updates an existing Children object in the database.
     *
     * @param children The Children object to update.
     */
    @Update
    void updateChildren(Children children);

    /**
     * Inserts a new Children object into the database.
     * If a conflict occurs, it replaces the existing entry.
     *
     * @param children The Children object to insert or replace.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertChildren(Children children);

    /**
     * Retrieves a LiveData object of a Children with the specified ID from the database.
     *
     * @param id The ID of the Children to retrieve.
     * @return LiveData object containing the Children with the specified ID.
     */
    @Query("select * From children where id like :id")
    LiveData<Children> getChildren(int id);
}
