package com.etb.filemanager.data.trash

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Metadata about one trashed file or folder. The content itself lives on disk at [trashPath]. */
@Entity(tableName = "trash_items")
data class TrashItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalPath: String,
    val name: String,
    val trashPath: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
    val deletedAt: Long
)
