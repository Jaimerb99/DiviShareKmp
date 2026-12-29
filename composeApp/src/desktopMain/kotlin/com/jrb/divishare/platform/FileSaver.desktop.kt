package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberFileSaver(): FileSaver {
    val scope = rememberCoroutineScope()
    return remember {
        FileSaver { file ->
            scope.launch(Dispatchers.IO) {
                val target = chooseTarget(file.name) ?: return@launch
                runCatching {
                    target.writeBytes(file.bytes)
                    // Shown at once: whoever exports something wants to see it
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) Desktop.getDesktop().open(target)
                }
            }
        }
    }
}

// The dialog of the system already asks before replacing a file
private fun chooseTarget(name: String): File? {
    val dialog = FileDialog(null as Frame?, "", FileDialog.SAVE).apply {
        file = name
        isVisible = true
    }
    val chosen = dialog.file ?: return null
    return File(dialog.directory, chosen)
}
