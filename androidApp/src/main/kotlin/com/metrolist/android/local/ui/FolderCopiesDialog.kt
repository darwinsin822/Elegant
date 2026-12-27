package com.metrolist.android.local.ui

import android.Manifest
import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.metrolist.android.local.model.LocalFolder
import com.metrolist.android.local.scanner.AudioCopy
import com.metrolist.android.local.scanner.findFolderCopies
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.delete
import com.metrolist.shared.generated.resources.local_checking_copies
import com.metrolist.shared.generated.resources.local_copies_error
import com.metrolist.shared.generated.resources.local_delete_copies
import com.metrolist.shared.generated.resources.local_find_copies
import com.metrolist.shared.generated.resources.local_no_copies
import com.metrolist.shared.generated.resources.ok
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.io.File

private enum class CopyStep { SCAN, REVIEW, DELETE, WAITING, ERROR }

@Composable
internal fun FolderCopiesDialog(
    folder: LocalFolder,
    nowPlayingId: String?,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val playing by rememberUpdatedState(nowPlayingId)
    var step by remember(folder) { mutableStateOf(CopyStep.SCAN) }
    var copies by remember(folder) { mutableStateOf(emptyList<AudioCopy>()) }
    val finish = {
        onRefresh()
        onDismiss()
    }
    val consent =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (Build.VERSION.SDK_INT == 29 && result.resultCode == Activity.RESULT_OK) {
                step = CopyStep.DELETE
            } else {
                finish()
            }
        }
    val writeAccess =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            step = if (granted) CopyStep.DELETE else CopyStep.ERROR
        }

    LaunchedEffect(step) {
        if (step != CopyStep.SCAN && step != CopyStep.DELETE) return@LaunchedEffect
        try {
            val verified = withContext(Dispatchers.IO) { resolver.findFolderCopies(folder, playing) }
            if (step == CopyStep.SCAN) {
                copies = verified.take(2000)
                step = CopyStep.REVIEW
                return@LaunchedEffect
            }
            // Recheck both the keeper and the copies after the user has reviewed the names.
            check(copies.all { it in verified && it.remove.songId != playing })
            if (Build.VERSION.SDK_INT >= 30) {
                val request = MediaStore.createDeleteRequest(resolver, copies.map { Uri.parse(it.remove.uri) })
                step = CopyStep.WAITING
                consent.launch(IntentSenderRequest.Builder(request).build())
            } else if (Build.VERSION.SDK_INT <= 28 &&
                context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
            ) {
                step = CopyStep.WAITING
                writeAccess.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                while (copies.isNotEmpty()) {
                    val file = copies.first().remove
                    check(file.songId != playing)
                    val count = withContext(Dispatchers.IO) { resolver.delete(Uri.parse(file.uri), null, null) }
                    check(count == 1)
                    copies = copies.drop(1)
                }
                finish()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT == 29 && e is RecoverableSecurityException) {
                step = CopyStep.WAITING
                consent.launch(IntentSenderRequest.Builder(e.userAction.actionIntent).build())
            } else {
                onRefresh()
                step = CopyStep.ERROR
            }
        }
    }

    val review = step == CopyStep.REVIEW && copies.isNotEmpty()
    val busy = step == CopyStep.DELETE || step == CopyStep.WAITING
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(Res.string.local_find_copies)) },
        text = {
            Column {
                Text(folder.path)
                when {
                    step == CopyStep.ERROR -> {
                        Text(stringResource(Res.string.local_copies_error))
                    }

                    step != CopyStep.REVIEW -> {
                        Text(stringResource(Res.string.local_checking_copies))
                    }

                    copies.isEmpty() -> {
                        Text(stringResource(Res.string.local_no_copies))
                    }

                    else -> {
                        Text(stringResource(Res.string.local_delete_copies, copies.size))
                        LazyColumn(Modifier.heightIn(max = 260.dp)) {
                            items(copies) { Text(File(it.remove.path).name) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (review) {
                TextButton(onClick = { step = CopyStep.DELETE }) { Text(stringResource(Res.string.delete)) }
            }
        },
        dismissButton = {
            if (!busy) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(if (review || step == CopyStep.SCAN) Res.string.cancel else Res.string.ok))
                }
            }
        },
    )
}
