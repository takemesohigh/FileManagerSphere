package com.etb.filemanager.compose.feature.presentation.recentfiles

enum class RecentFileKind { AUDIO, VIDEO, APK, ARCHIVE, DOCUMENT, OTHER }

data class RecentFile(
    val path: String,
    val name: String,
    val folderName: String,
    val sizeBytes: Long,
    val modifiedMillis: Long,
    val kind: RecentFileKind
)
