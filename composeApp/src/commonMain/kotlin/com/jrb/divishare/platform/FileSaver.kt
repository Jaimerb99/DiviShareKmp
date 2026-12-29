package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

/** A file made by the app or the server, ready to leave it. */
class ExportedFile(val name: String, val mimeType: String, val bytes: ByteArray)

/**
 * Hands a file over to the person in the way each platform does it: the share sheet on Android and iOS (to save, print
 * or send it), a dialog to choose the folder on a computer, a download in the browser.
 */
fun interface FileSaver {
    fun save(file: ExportedFile)
}

@Composable
expect fun rememberFileSaver(): FileSaver
