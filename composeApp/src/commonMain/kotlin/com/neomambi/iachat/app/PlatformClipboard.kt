// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import androidx.compose.runtime.Composable

@Composable
expect fun rememberClipboardCopier(): (text: String) -> Unit
