// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.analytics

import android.content.Context
import com.google.firebase.FirebaseApp

/**
 * True when Firebase was set up by the `google-services` plugin, i.e. the app
 * was built with a `google-services.json` (store builds only). Without it no
 * Firebase API may be touched: Crashlytics would throw.
 */
fun firebaseConfigured(context: Context): Boolean =
    runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
