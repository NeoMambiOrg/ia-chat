// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

import Foundation
import FirebaseCore
import FirebaseAnalytics
import FirebaseCrashlytics
import ComposeApp

/// Swift implementation of the Kotlin `NativeAnalyticsBridge`.
///
/// Firebase only starts when `GoogleService-Info.plist` is bundled (the iOS
/// app must be registered in the Firebase project first); without it every
/// call is a no-op, so the app works the same with or without analytics.
final class FirebaseBridge: NativeAnalyticsBridge {

    private let enabled: Bool

    init() {
        if Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil {
            FirebaseApp.configure()
            enabled = true
        } else {
            print("[FirebaseBridge] GoogleService-Info.plist not bundled; analytics disabled")
            enabled = false
        }
    }

    func logEvent(name: String, params_ params: [String: Any]) {
        guard enabled else { return }
        Analytics.logEvent(name, parameters: params)
    }

    func setUserProperty(name: String, value: String?) {
        guard enabled else { return }
        Analytics.setUserProperty(value, forName: name)
    }

    func setUserId(userId: String?) {
        guard enabled else { return }
        Crashlytics.crashlytics().setUserID(userId ?? "")
    }

    func setCustomKey(key: String, value: Any) {
        guard enabled else { return }
        Crashlytics.crashlytics().setCustomValue(value, forKey: key)
    }

    func log(message: String) {
        guard enabled else { return }
        Crashlytics.crashlytics().log(message)
    }

    func recordException(name: String, reason: String, stackTrace: String) {
        guard enabled else { return }
        let model = ExceptionModel(name: name, reason: reason)
        model.stackTrace = stackTrace
            .split(separator: "\n")
            .map { StackFrame(symbol: $0.trimmingCharacters(in: .whitespaces), file: "", line: 0) }
        Crashlytics.crashlytics().record(exceptionModel: model)
    }
}
