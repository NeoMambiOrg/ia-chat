// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.neomambi.iachat.platform.IosPresenter
import platform.UIKit.UIUserInterfaceStyle

/**
 * The status bar follows the window's interface style, so forcing it to the
 * app theme also keeps system sheets (pickers, share sheet) consistent with it.
 */
@Composable
actual fun ApplyStatusBarAppearance(isDark: Boolean) {
    SideEffect {
        IosPresenter.keyWindow()?.overrideUserInterfaceStyle =
            if (isDark) UIUserInterfaceStyle.UIUserInterfaceStyleDark else UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }
}
