// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIPasteboard

@Composable
actual fun rememberClipboardCopier(): (text: String) -> Unit = remember {
    // iOS shows its own paste banner; no extra confirmation needed.
    { text -> UIPasteboard.generalPasteboard.string = text }
}
