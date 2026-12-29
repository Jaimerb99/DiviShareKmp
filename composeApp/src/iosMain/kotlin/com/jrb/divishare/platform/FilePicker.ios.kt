@file:OptIn(ExperimentalForeignApi::class)

package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeCommaSeparatedText
import platform.UniformTypeIdentifiers.UTTypeData
import platform.darwin.NSObject

@Composable
actual fun rememberFilePicker(onPicked: (PickedFile) -> Unit): () -> Unit {
    val currentCallback by rememberUpdatedState(onPicked)
    // The controller only keeps a weak reference to its delegate, so it lives here
    val delegate = remember { DocumentDelegate { currentCallback(it) } }
    return remember {
        {
            // A copy of its own: the original may be in the cloud or belong to another app
            val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeCommaSeparatedText, UTTypeData), asCopy = true)
            picker.delegate = delegate
            topViewController()?.presentViewController(picker, animated = true, completion = null)
        }
    }
}

private class DocumentDelegate(private val onPicked: (PickedFile) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL ?: return
        val data = NSData.dataWithContentsOfURL(url) ?: return
        onPicked(PickedFile(url.lastPathComponent.orEmpty(), data.toByteArray()))
    }
}
