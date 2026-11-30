package com.etb.filemanager.data.trash

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * exportSchema is false on purpose and the Room Gradle plugin is not used, so no schema path is
 * passed to KSP. A project folder with spaces in its path therefore builds fine.
 */
@Database(entities = [TrashItem::class], version = 1, exportSchema = false)
abstract class TrashDatabase : RoomDatabase() {
    abstract fun trashDao(): TrashDao

    companion object {
        @Volatile
        private var instance: TrashDatabase? = null

        fun get(context: Context): TrashDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrashDatabase::class.java,
                    "trash_database"
                ).build().also { instance = it }
            }
    }
}
