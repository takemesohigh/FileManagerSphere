package com.etb.filemanager.compose.feature.presentation.recentfiles

import android.content.Context
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Loads the most recently modified non-image files from MediaStore.
 * Images are skipped because the home screen already shows Recent Images. Hidden folders and
 * app data folders (anything under /Android/) are skipped. Files the media scanner has not
 * indexed do not appear.
 */
object RecentFilesLoader {
    private const val LIMIT = 10
    private const val MAX_ROWS_SCANNED = 300

    private val archiveExtensions = setOf("zip", "rar", "7z", "tar", "gz", "tgz", "xz", "bz2", "zst")
    private val documentExtensions = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "odt", "ods", "csv", "md", "epub"
    )

    suspend fun load(context: Context): List<RecentFile> = withContext(Dispatchers.IO) {
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(FileColumns.DATA, FileColumns.SIZE, FileColumns.DATE_MODIFIED, FileColumns.MEDIA_TYPE)
        val selection = "${FileColumns.MEDIA_TYPE} != ? AND ${FileColumns.MIME_TYPE} IS NOT NULL AND ${FileColumns.SIZE} > 0"
        val selectionArgs = arrayOf(FileColumns.MEDIA_TYPE_IMAGE.toString())
        val sortOrder = "${FileColumns.DATE_MODIFIED} DESC"

        val result = ArrayList<RecentFile>()
        try {
            context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val dataIndex = cursor.getColumnIndexOrThrow(FileColumns.DATA)
                val sizeIndex = cursor.getColumnIndexOrThrow(FileColumns.SIZE)
                val dateIndex = cursor.getColumnIndexOrThrow(FileColumns.DATE_MODIFIED)
                val typeIndex = cursor.getColumnIndexOrThrow(FileColumns.MEDIA_TYPE)
                var scanned = 0
                while (cursor.moveToNext() && result.size < LIMIT && scanned < MAX_ROWS_SCANNED) {
                    scanned++
                    val path = cursor.getString(dataIndex) ?: continue
                    if (isExcluded(path)) continue
                    val file = File(path)
                    if (!file.isFile) continue
                    result.add(
                        RecentFile(
                            path = path,
                            name = file.name,
                            folderName = file.parentFile?.name.orEmpty(),
                            sizeBytes = cursor.getLong(sizeIndex),
                            modifiedMillis = cursor.getLong(dateIndex) * 1000L,
                            kind = kindOf(file.extension.lowercase(), cursor.getInt(typeIndex))
                        )
                    )
                }
            }
        } catch (e: SecurityException) {
            // No storage permission yet: show nothing.
        }
        result
    }

    private fun isExcluded(path: String): Boolean {
        if (path.contains("/Android/")) return true
        return path.split('/').any { it.length > 1 && it.startsWith(".") }
    }

    private fun kindOf(extension: String, mediaType: Int): RecentFileKind = when {
        mediaType == FileColumns.MEDIA_TYPE_AUDIO -> RecentFileKind.AUDIO
        mediaType == FileColumns.MEDIA_TYPE_VIDEO -> RecentFileKind.VIDEO
        extension == "apk" -> RecentFileKind.APK
        extension in archiveExtensions -> RecentFileKind.ARCHIVE
        extension in documentExtensions -> RecentFileKind.DOCUMENT
        else -> RecentFileKind.OTHER
    }
}
