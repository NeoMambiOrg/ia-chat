// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.platform

import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIUserInterfaceIdiomPad
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.Foundation.NSURL
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Presents UIKit controllers over the Compose host from anywhere in the app. */
internal object IosPresenter {

    fun keyWindow(): UIWindow? =
        UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
            .let { windows -> windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull() }

    fun topViewController(): UIViewController? {
        var top = keyWindow()?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }

    fun present(controller: UIViewController) {
        dispatch_async(dispatch_get_main_queue()) {
            val top = topViewController() ?: return@dispatch_async
            // iPad requires an anchor for popover-style controllers.
            if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) {
                controller.popoverPresentationController?.let { popover ->
                    popover.sourceView = top.view
                    popover.sourceRect = top.view.bounds
                    popover.permittedArrowDirections = 0u
                }
            }
            top.presentViewController(controller, animated = true, completion = null)
        }
    }

    fun shareFile(path: String) {
        present(
            UIActivityViewController(
                activityItems = listOf(NSURL.fileURLWithPath(path)),
                applicationActivities = null,
            ),
        )
    }
}
