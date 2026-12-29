@file:OptIn(ExperimentalForeignApi::class)

package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.writeToURL

@Composable
actual fun rememberFileSaver(): FileSaver = remember {
    FileSaver { file ->
        val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + file.name)
        if (file.bytes.toNSData().writeToURL(url, atomically = true)) presentShareSheet(listOf(url))
    }
}
