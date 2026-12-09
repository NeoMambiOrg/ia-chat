// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.share

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Bridge between the platform's "open .nmiac file" intent (handled in
 * MainActivity) and the ChatViewModel that performs the import. The Activity
 * pushes the URI here on every `onCreate` / `onNewIntent`; the ViewModel
 * collects from the same flow and consumes it once.
 *
 * Using a singleton SharedFlow lets us keep MainActivity ignorant of the
 * ViewModel lifecycle: the Activity only needs to know that "something
 * downstream" listens, the ViewModel handles re-collection on rotation.
 */
class PendingChatImports {
    // BufferOverflow.DROP_OLDEST: if a second URI arrives before the ViewModel
    // collected the first one, we prefer the newer (likely a user double-tap
    // on a different file).
    private val _uris = MutableSharedFlow<String>(
        replay = 1,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val uris: SharedFlow<String> = _uris.asSharedFlow()

    fun push(uri: String) {
        _uris.tryEmit(uri)
    }
}
