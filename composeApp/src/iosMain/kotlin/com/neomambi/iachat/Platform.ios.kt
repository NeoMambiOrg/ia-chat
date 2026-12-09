// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat

import com.neomambi.freedom.offlineai.platform.IosFiles
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile
import platform.UIKit.UIDevice

class IOSPlatform: Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
    override val id: String = "ios"
    override val supportsCustomModelsDir: Boolean = false

    /** Debug builds: `<Documents>/catalog_override.json`, e.g. copied with `xcrun simctl`. */
    @OptIn(kotlin.experimental.ExperimentalNativeApi::class, kotlinx.cinterop.BetaInteropApi::class)
    override fun debugCatalogOverride(): String? {
        if (!kotlin.native.Platform.isDebugBinary) return null
        val path = "${IosFiles.documentsDir}/catalog_override.json"
        if (!IosFiles.exists(path)) return null
        return NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null)
    }
}

actual fun getPlatform(): Platform = IOSPlatform()
