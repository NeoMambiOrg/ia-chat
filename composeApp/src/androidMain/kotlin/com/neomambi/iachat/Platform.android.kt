// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import org.koin.mp.KoinPlatform

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
    override val id: String = "android"

    override fun debugCatalogOverride(): String? = runCatching {
        val context: Context = KoinPlatform.getKoin().get()
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return null
        val file = java.io.File(context.getExternalFilesDir(null), "catalog_override.json")
        if (file.isFile) file.readText() else null
    }.getOrNull()
}

actual fun getPlatform(): Platform = AndroidPlatform()
