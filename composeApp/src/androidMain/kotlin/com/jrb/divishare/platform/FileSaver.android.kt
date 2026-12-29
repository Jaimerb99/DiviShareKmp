package com.jrb.divishare.platform

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Declared in androidApp/src/main/res/xml/file_paths.xml
private const val EXPORT_FOLDER = "exports"
private const val FILE_PROVIDER_SUFFIX = ".fileprovider"

@Composable
actual fun rememberFileSaver(): FileSaver {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(context) {
        FileSaver { file ->
            scope.launch {
                val saved = withContext(Dispatchers.IO) { writeToCache(context, file) }
                context.startActivity(shareIntent(context, saved, file.mimeType))
            }
        }
    }
}

// Only the last file is kept: an export has personal data and must not pile up on the phone
private fun writeToCache(context: Context, file: ExportedFile): File {
    val folder = File(context.cacheDir, EXPORT_FOLDER).apply { deleteRecursively(); mkdirs() }
    return File(folder, file.name).apply { writeBytes(file.bytes) }
}

private fun shareIntent(context: Context, file: File, mimeType: String): Intent {
    val uri = FileProvider.getUriForFile(context, context.packageName + FILE_PROVIDER_SUFFIX, file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        // With the clip data the share sheet can show a preview and passes the permission on
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, file.name)
}
