package com.etb.filemanager.data.trash

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrashDao {
    @Query("SELECT * FROM trash_items ORDER BY deletedAt DESC")
    fun observeAll(): Flow<List<TrashItem>>

    @Query("SELECT * FROM trash_items")
    suspend fun getAll(): List<TrashItem>

    @Insert
    suspend fun insert(item: TrashItem): Long

    @Delete
    suspend fun delete(item: TrashItem)
}
