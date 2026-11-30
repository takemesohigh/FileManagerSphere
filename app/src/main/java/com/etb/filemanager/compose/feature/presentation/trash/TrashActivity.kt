package com.etb.filemanager.compose.feature.presentation.trash

import android.os.Bundle
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.etb.filemanager.R
import com.etb.filemanager.compose.feature.provider.BaseScreen
import com.etb.filemanager.data.trash.TrashItem
import com.etb.filemanager.data.trash.TrashManager
import com.etb.filemanager.ui.theme.FileManagerTheme
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Experimental trash screen: lists trashed items and lets the user restore or delete them. */
class TrashActivity : BaseScreen() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FileManagerTheme {
                TrashScreen(onBack = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrashScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trashItems by TrashManager.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    var itemToDelete by remember { mutableStateOf<TrashItem?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.experimental_trash_can)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (trashItems.isNotEmpty()) {
                        TextButton(onClick = { confirmEmpty = true }) {
                            Text(stringResource(R.string.empty_trash))
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (trashItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.trash_is_empty))
            }
        } else {
            LazyColumn(modifier = Modifier.padding(padding)) {
                item {
                    Text(
                        text = stringResource(R.string.trash_retention_note, TrashManager.RETENTION_DAYS),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                items(trashItems, key = { it.id }) { trashItem ->
                    TrashRow(
                        item = trashItem,
                        onRestore = {
                            scope.launch {
                                if (!TrashManager.restore(trashItem)) {
                                    Toast.makeText(context, R.string.trash_restore_failed, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onDelete = { itemToDelete = trashItem }
                    )
                }
            }
        }
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(stringResource(R.string.delete_permanently)) },
            text = { Text(target.name) },
            confirmButton = {
                TextButton(onClick = {
                    itemToDelete = null
                    scope.launch { TrashManager.deletePermanently(target) }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) { Text(stringResource(R.string.dialog_cancel)) }
            }
        )
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text(stringResource(R.string.empty_trash)) },
            text = { Text(stringResource(R.string.trash_confirm_empty)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmEmpty = false
                    scope.launch { TrashManager.emptyTrash() }
                }) { Text(stringResource(R.string.empty_trash)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) { Text(stringResource(R.string.dialog_cancel)) }
            }
        )
    }
}

@Composable
private fun TrashRow(item: TrashItem, onRestore: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    val size = Formatter.formatShortFileSize(context, item.sizeBytes)
    val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.deletedAt))

    ListItem(
        headlineContent = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text("${item.originalPath}\n$size · $date", maxLines = 3, overflow = TextOverflow.Ellipsis)
        },
        leadingContent = {
            Icon(if (item.isDirectory) Icons.Default.Folder else Icons.Default.Description, contentDescription = null)
        },
        trailingContent = {
            Row {
                IconButton(onClick = onRestore) {
                    Icon(Icons.Default.Restore, contentDescription = stringResource(R.string.restore))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteForever, contentDescription = stringResource(R.string.delete_permanently))
                }
            }
        }
    )
}
