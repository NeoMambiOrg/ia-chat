// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.AVFAudio.AVAudioApplication
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberAudioPermissionLauncher(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onResult)
    return remember {
        {
            AVAudioApplication.requestRecordPermissionWithCompletionHandler { granted ->
                dispatch_async(dispatch_get_main_queue()) { callback(granted) }
            }
        }
    }
}

/** Used for the "download finished" notification while the app is in the background. */
@Composable
actual fun rememberNotificationsPermissionLauncher(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onResult)
    return remember {
        {
            UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
                UNAuthorizationOptionAlert or UNAuthorizationOptionSound,
            ) { granted, _ ->
                dispatch_async(dispatch_get_main_queue()) { callback(granted) }
            }
        }
    }
}

/** Micrófono primero y, si se concede, el reconocimiento de voz de iOS. */
@Composable
actual fun rememberSpeechPermissionLauncher(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onResult)
    return remember {
        {
            AVAudioApplication.requestRecordPermissionWithCompletionHandler { mic ->
                if (!mic) {
                    dispatch_async(dispatch_get_main_queue()) { callback(false) }
                } else {
                    platform.Speech.SFSpeechRecognizer.requestAuthorization { status ->
                        val ok = status ==
                            platform.Speech.SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized
                        dispatch_async(dispatch_get_main_queue()) { callback(ok) }
                    }
                }
            }
        }
    }
}
