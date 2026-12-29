@file:OptIn(ExperimentalForeignApi::class)

package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberTextSharer(): TextSharer = remember { TextSharer { text -> presentShareSheet(listOf(text)) } }

internal fun presentShareSheet(items: List<Any>) {
    val controller = topViewController() ?: return
    val sheet = UIActivityViewController(activityItems = items, applicationActivities = null)
    // On an iPad the sheet is a bubble that has to come out of somewhere; without this the app would close
    sheet.popoverPresentationController?.let { popover ->
        popover.sourceView = controller.view
        controller.view.bounds.useContents {
            popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 1.0, 1.0)
        }
    }
    controller.presentViewController(sheet, animated = true, completion = null)
}
