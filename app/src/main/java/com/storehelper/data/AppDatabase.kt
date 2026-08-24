package com.storehelper.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Single Room database for the whole app — one database, one table (tech spec §2).
 *
 * Fully offline: the DB file lives in app-private storage and survives app updates.
 */
@Database(
    entities = [Product::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productDao(): ProductDao

    companion object {
        private const val DB_NAME = "store_helper.db"

        @Volatile
        private var instance: AppDatabase? = null

        /** Returns the process-wide singleton database instance. */
        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME,
                ).build().also { instance = it }
            }
    }
}
