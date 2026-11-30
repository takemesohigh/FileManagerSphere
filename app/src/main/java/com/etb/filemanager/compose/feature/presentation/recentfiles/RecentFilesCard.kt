package com.etb.filemanager.compose.feature.presentation.recentfiles

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etb.filemanager.R

/** "Recent files" card for the home screen. Draws nothing when [files] is empty. */
@Composable
fun RecentFilesCard(
    files: List<RecentFile>,
    onOpen: (RecentFile) -> Unit,
    modifier: Modifier = Modifier
) {
    if (files.isEmpty()) return
    val context = LocalContext.current

    Column(modifier = modifier.padding(16.dp)) {
        Text(
            text = stringResource(R.string.recent_files),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            files.forEach { file ->
                val size = Formatter.formatShortFileSize(context, file.sizeBytes)
                val age = DateUtils.getRelativeTimeSpanString(
                    file.modifiedMillis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
                ).toString()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(file) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = iconFor(file.kind), contentDescription = null)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${file.folderName} · $size · $age",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun iconFor(kind: RecentFileKind): ImageVector = when (kind) {
    RecentFileKind.AUDIO -> Icons.Default.MusicNote
    RecentFileKind.VIDEO -> Icons.Default.Movie
    RecentFileKind.APK -> Icons.Default.Android
    RecentFileKind.ARCHIVE -> Icons.Default.Archive
    RecentFileKind.DOCUMENT -> Icons.Default.Description
    RecentFileKind.OTHER -> Icons.Default.AttachFile
}
