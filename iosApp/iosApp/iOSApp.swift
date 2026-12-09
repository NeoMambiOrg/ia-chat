// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

import SwiftUI
import UserNotifications
import ComposeApp

class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        // The bridges must be in place before any Kotlin code runs: Koin is
        // started here, ahead of the first Compose frame.
        BackgroundDownloadBridge.shared.activate()
        // Models come from the CAVS DB hub when possible (see CavsDeliveryBridge).
        CavsDeliveries.shared.install(delivery: CavsDeliveryBridge())
        IosApp.shared.start(
            llmBridge: LiteRtLlmBridge(),
            downloadBridge: BackgroundDownloadBridge.shared,
            analyticsBridge: FirebaseBridge()
        )
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    /// iOS relaunches the app in the background when a model download finishes.
    func application(
        _ application: UIApplication,
        handleEventsForBackgroundURLSession identifier: String,
        completionHandler: @escaping () -> Void
    ) {
        if identifier == BackgroundDownloadBridge.sessionIdentifier {
            BackgroundDownloadBridge.shared.backgroundCompletionHandler = completionHandler
            BackgroundDownloadBridge.shared.activate()
        } else {
            completionHandler()
        }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound])
    }
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate

    var body: some Scene {
        WindowGroup {
            ContentView()
                // `.iacnm` chat exports opened from Files, Mail, WhatsApp, AirDrop…
                .onOpenURL { url in
                    IosApp.shared.handleOpenUrl(url: url.absoluteString)
                }
        }
    }
}
