package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberFilePicker(onPicked: (PickedFile) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val currentCallback by rememberUpdatedState(onPicked)
    return remember {
        {
            scope.launch {
                val file = withContext(Dispatchers.IO) { choose() }
                if (file != null) currentCallback(file)
            }
        }
    }
}

private fun choose(): PickedFile? {
    val dialog = FileDialog(null as Frame?, "", FileDialog.LOAD).apply { isVisible = true }
    val name = dialog.file ?: return null
    return runCatching { PickedFile(name, File(dialog.directory, name).readBytes()) }.getOrNull()
}
