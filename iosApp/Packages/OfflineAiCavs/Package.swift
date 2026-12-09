// swift-tools-version:5.9
// SPDX-License-Identifier: Apache-2.0
//
// The native CAVS DB client used to pull models from Neo Mambí's model hub.
// `OfflineAiCavsFFI` is a prebuilt XCFramework (Apache-2.0; its source is not
// public) attached to the freedom-offline-ai release. To build against a local
// copy instead, put `OfflineAiCavsFFI.xcframework` next to this file.

import Foundation
import PackageDescription

let localFramework = URL(fileURLWithPath: #filePath)
    .deletingLastPathComponent()
    .appendingPathComponent("OfflineAiCavsFFI.xcframework")
let useLocal = FileManager.default.fileExists(atPath: localFramework.path)

let package = Package(
    name: "OfflineAiCavs",
    platforms: [.iOS(.v15)],
    products: [
        .library(name: "OfflineAiCavs", targets: ["OfflineAiCavs"]),
    ],
    targets: [
        useLocal
            ? .binaryTarget(name: "OfflineAiCavsFFI", path: "OfflineAiCavsFFI.xcframework")
            : .binaryTarget(
                name: "OfflineAiCavsFFI",
                url: "https://github.com/NeoMambiOrg/freedom-offline-ai/releases/download/v0.2.0/OfflineAiCavsFFI.xcframework.zip",
                checksum: "b35f30f15f093c9b8c35bb8517afadb417dd0416a3e6758388f613bfbf992d92"
            ),
        .target(
            name: "OfflineAiCavs",
            dependencies: ["OfflineAiCavsFFI"],
            path: "Sources/OfflineAiCavs"
        ),
    ]
)
