package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

/** A file chosen by the person. */
class PickedFile(val name: String, val bytes: ByteArray)

/** Returns what opens the file chooser of the device. Nothing happens when it is closed without choosing. */
@Composable
expect fun rememberFilePicker(onPicked: (PickedFile) -> Unit): () -> Unit
