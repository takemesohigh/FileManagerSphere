package com.etb.filemanager.data.trash

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Moves files into an app-owned trash folder and keeps only metadata in Room.
 * Call [init] once from the Application class.
 */
object TrashManager {
    const val RETENTION_DAYS = 30L

    private const val TAG = "TrashManager"
    private lateinit var appContext: Context
    private val dao by lazy { TrashDatabase.get(appContext).trashDao() }

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun observeAll(): Flow<List<TrashItem>> = dao.observeAll()

    private fun trashRoot(): File {
        val base = appContext.getExternalFilesDir(null) ?: appContext.filesDir
        return File(base, ".trash").also { it.mkdirs() }
    }

    /** Moves [path] to the trash. Returns false (and leaves the file alone) if it could not be moved. */
    suspend fun moveToTrash(path: String): Boolean = withContext(Dispatchers.IO) {
        val source = File(path)
        if (!source.exists()) return@withContext false

        val holder = File(trashRoot(), UUID.randomUUID().toString())
        holder.mkdirs()
        val target = File(holder, source.name)
        val isDirectory = source.isDirectory
        val size = sizeOf(source)

        if (!moveFile(source, target)) {
            holder.deleteRecursively()
            Log.w(TAG, "Could not move to trash: $path")
            return@withContext false
        }

        dao.insert(
            TrashItem(
                originalPath = source.absolutePath,
                name = source.name,
                trashPath = target.absolutePath,
                sizeBytes = size,
                isDirectory = isDirectory,
                deletedAt = System.currentTimeMillis()
            )
        )
        true
    }

    /** Restores [item] to its original location, using a numbered name if that name is taken. */
    suspend fun restore(item: TrashItem): Boolean = withContext(Dispatchers.IO) {
        val stored = File(item.trashPath)
        if (!stored.exists()) {
            dao.delete(item)
            return@withContext false
        }
        val original = File(item.originalPath)
        original.parentFile?.mkdirs()
        val target = uniqueTarget(original, item.isDirectory)
        if (!moveFile(stored, target)) return@withContext false

        stored.parentFile?.deleteRecursively()
        dao.delete(item)
        true
    }

    suspend fun deletePermanently(item: TrashItem) = withContext(Dispatchers.IO) {
        File(item.trashPath).parentFile?.deleteRecursively()
        dao.delete(item)
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        dao.getAll().forEach { item ->
            File(item.trashPath).parentFile?.deleteRecursively()
            dao.delete(item)
        }
    }

    /** Removes items older than [RETENTION_DAYS] and database rows whose files are gone. */
    suspend fun purgeExpired() = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(RETENTION_DAYS)
        dao.getAll().forEach { item ->
            val missing = !File(item.trashPath).exists()
            if (missing) {
                dao.delete(item)
            } else if (item.deletedAt < cutoff) {
                File(item.trashPath).parentFile?.deleteRecursively()
                dao.delete(item)
            }
        }
    }

    private fun sizeOf(file: File): Long =
        if (file.isDirectory) file.walkTopDown().filter { it.isFile }.sumOf { it.length() } else file.length()

    /** Fast rename when possible; otherwise copy, then delete the source. */
    private fun moveFile(source: File, target: File): Boolean {
        if (source.renameTo(target)) return true
        return try {
            if (!source.copyRecursively(target, overwrite = false)) {
                target.deleteRecursively()
                false
            } else {
                // The copy is complete, so the item is safe in its new place even if some
                // leftovers of the source cannot be removed.
                source.deleteRecursively()
                true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Copy fallback failed: ${e.message}")
            target.deleteRecursively()
            false
        }
    }

    private fun uniqueTarget(original: File, isDirectory: Boolean): File {
        if (!original.exists()) return original
        val parent = original.parentFile
        val hasExtension = !isDirectory && original.extension.isNotEmpty() &&
                original.nameWithoutExtension.isNotEmpty()
        val base = if (hasExtension) original.nameWithoutExtension else original.name
        val extension = if (hasExtension) "." + original.extension else ""
        var index = 1
        while (true) {
            val candidate = File(parent, "$base ($index)$extension")
            if (!candidate.exists()) return candidate
            index++
        }
    }
}
