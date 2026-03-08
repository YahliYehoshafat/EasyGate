package com.example.easygate_001;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Room database class for managing User information and related entities.
 */
@Database(entities = {GateDB.class, Relays.class, Children.class}, version = 2)
public abstract class UserDatabase extends RoomDatabase {
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    /**
     * Provides access to GatesDao operations.
     *
     * @return GatesDao object for interacting with GateDB entity.
     */
    public abstract GatesDao gatesDao();

    /**
     * Provides access to RelaysDao operations.
     *
     * @return RelaysDao object for interacting with Relays entity.
     */
    public abstract RelaysDao relaysDao();

    /**
     * Provides access to ChildrenDao operations.
     *
     * @return ChildrenDao object for interacting with Children entity.
     */
    public abstract ChildrenDao childrenDao();

    private static volatile UserDatabase INSTANCE;

    /**
     * Retrieves the singleton instance of UserDatabase.
     *
     * @param context The application context.
     * @return The singleton instance of UserDatabase.
     */
    public static UserDatabase getDatabase(final Context context){
        if(INSTANCE == null){
            synchronized (UserDatabase.class){
                if(INSTANCE == null){
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            UserDatabase.class, "UserDB")
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
