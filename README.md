# IA Chat

**AI that lives on your phone.** No servers, no internet after the model is
downloaded, and conversations never leave the device.

IA Chat is Neo Mambí's private AI assistant, made for people in Cuba, where
mobile data is expensive, connections drop and many AI services are blocked or
need a foreign card. The user downloads a model once (or receives it from
another phone) and from then on everything runs on their own hardware. The
interface is in Spanish.

[![CI](https://github.com/NeoMambiOrg/ia-chat/actions/workflows/ci.yml/badge.svg)](https://github.com/NeoMambiOrg/ia-chat/actions/workflows/ci.yml)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

- Google Play: <https://play.google.com/store/apps/details?id=com.neomambi.iachat>
- Built on the [Freedom Offline AI SDK](https://github.com/NeoMambiOrg/freedom-offline-ai)

## Features

- Chat with on-device models (Gemma 4, Qwen 2.5, DeepSeek-R1 Distill, …) with
  streaming answers, persistent conversations and "thinking" mode.
- Images and voice notes as input for multimodal models; dictation and
  read-aloud with the system speech services.
- Ask questions about your own documents (PDF, text) with a local vector index.
- Resumable background downloads, and import of model files shared from another
  phone (Bluetooth, USB, SD card) so a model only has to be downloaded once
  per community.
- Per-model sampler settings, prompt library, chat export, light and dark
  themes; phones, tablets, foldables and iPad.

## Privacy

Prompts, answers, documents, images and audio are processed and stored on the
device only. Network access is used for the model catalogue
(`api.neomambi.com`) and model downloads (see [Where models come from](#where-models-come-from)).

Builds from this repository contain **no analytics**. The official store
builds add Firebase Analytics and Crashlytics configuration files, which are
not in the repository; they send usage events (screens, model downloads,
errors) and crash reports, never the content of conversations. See
[Firebase is optional](#firebase-is-optional).

## Where models come from

Models are downloaded, in this order, from:

1. **Neo Mambí's model hub** (`https://models.neomambi.com`), in
   [CAVS DB](https://github.com/NeoMambiOrg/freedom-offline-ai/blob/main/docs/MODEL_DELIVERY.md)
   format: the file arrives as content-defined chunks, each verified as it
   arrives; a download that is cut (network, app closed) continues where it
   stopped, and an update of a model only transfers the chunks that changed.
2. **Neo Mambí's direct copy** of the same file over HTTPS (Cloudflare R2,
   resumable), if the hub does not answer.
3. **Hugging Face**, the original source, as a last resort.

Whatever the route, the file must match the SHA-256 listed in the app's
catalogue before it is used. The hub and the direct copy are public and need no
key: [how to use them](https://github.com/NeoMambiOrg/freedom-offline-ai/blob/main/docs/MODEL_HUB_API.md).

The CAVS client is the optional artifact `com.neomambi.freedom:offline-ai-cavs`
(Android) and the `OfflineAiCavs` Swift package in
`iosApp/Packages/OfflineAiCavs` (iOS): a prebuilt native library under the
Apache License 2.0 whose source is not public. Remove them and the app
downloads every model over HTTPS, with no other change.

## Building

Requirements: JDK 21 (Gradle provisions it), the Android SDK (`ANDROID_HOME`
or `local.properties`), and for iOS a Mac with Xcode 16+.

### Android

```bash
./gradlew :composeApp:assembleDebug          # composeApp/build/outputs/apk/debug/
./gradlew :composeApp:testDebugUnitTest
```

Minimum Android 7.0 (API 24); models need a 64-bit (arm64) device and 4 GB of
RAM or more.

### iOS

```bash
cd iosApp
GIT_LFS_SKIP_SMUDGE=1 xcodebuild -project iosApp.xcodeproj -scheme iosApp \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' build
```

or open `iosApp/iosApp.xcodeproj` in Xcode. Set your own team in
`iosApp/Configuration/Config.xcconfig` to run on a device. Minimum iOS 18.2.

`GIT_LFS_SKIP_SMUDGE=1` is needed when Swift Package Manager resolves
LiteRT-LM: its repository tracks large files with Git LFS that the package
does not use and GitHub no longer serves. If Xcode cannot resolve the package,
set it in the environment Xcode is launched from
(`launchctl setenv GIT_LFS_SKIP_SMUDGE 1`).

### The Freedom Offline AI SDK

The app depends on `com.neomambi.freedom:offline-ai`, downloaded from the
SDK's Maven repository on GitHub Pages
(`https://neomambiorg.github.io/freedom-offline-ai/maven`); the version is
`freedomOfflineAi` in `gradle/libs.versions.toml`.

To work on the SDK and the app together, clone both side by side and build
with the SDK from source (a Gradle composite build):

```
parent/
├── freedom-offline-ai/
└── ia-chat/
```

```bash
./gradlew -PfreedomOfflineAi.local=true :composeApp:assembleDebug
```

To make it the default, including for Xcode builds, put
`freedomOfflineAi.local=true` in `~/.gradle/gradle.properties` (it is a Gradle
property; `local.properties` is not read for it). To test a locally published SDK
instead, pass `-PfreedomOfflineAi.repoUrl=file:///path/to/freedom-offline-ai/offline-ai/build/maven`.

On iOS, `iosApp/Packages/OfflineAiCavs` downloads `OfflineAiCavsFFI.xcframework`
from the SDK's release. To use a local build, put `OfflineAiCavsFFI.xcframework`
next to its `Package.swift`.

### Firebase is optional

Without configuration files the app builds and runs with analytics and crash
reporting disabled (no-op implementations):

- **Android**: the Google Services and Crashlytics Gradle plugins are applied
  only when `composeApp/google-services.json` exists. At runtime the app uses
  Firebase only if it was initialised.
- **iOS**: `FirebaseBridge.swift` configures Firebase only when
  `GoogleService-Info.plist` is in the app bundle (add it to the Xcode target
  yourself; it is not referenced by the project).

Both files are gitignored. Never commit them.

## How it is organised

```
composeApp/src/
├── commonMain   Compose Multiplatform UI, view models, Room database, model
│                catalogue, document search, analytics interfaces, Spanish texts
│                for the SDK (IaChatStrings)
├── androidMain  Android entry point, Koin module, speech, sharing, Firebase
└── iosMain      iOS entry point (IosApp.start), Koin module, speech, sharing
iosApp/          Xcode project, SwiftUI host, Swift bridges for LiteRT-LM,
                 background downloads and Firebase
fastlane/        Store release lanes (maintainers only, see docs/RELEASING.md)
```

Inference, downloads, model storage and import, embeddings, PDF text, audio
capture and memory metrics come from the Freedom Offline AI SDK. Models are
stored in app-private storage on Android and in `Documents/nmiac_models` on
iOS (visible in the Files app under "IA Chat").

## Forks and redistribution

You may build, modify and distribute the app under the Apache License 2.0. The
"Neo Mambí" name, logo and IA Chat icons are not licensed for use by forks:
change the app name, icons, `applicationId`/bundle identifier and the model
catalogue URL before distributing your own build. See [NOTICE](NOTICE).

## Credits

IA Chat began as a Kotlin Multiplatform port of
[Google AI Edge Gallery](https://github.com/google-ai-edge/gallery)
(Apache-2.0); see [NOTICE](NOTICE) and
[THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md). It runs models with
Google's [LiteRT-LM](https://github.com/google-ai-edge/LiteRT-LM). Google does
not sponsor or endorse this project. Models keep their own licences:
[MODEL_TERMS.md](MODEL_TERMS.md).

## Contributing

Bug reports, translations and pull requests are welcome: see
[CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md).
Report security problems privately: [SECURITY.md](SECURITY.md).

## License

Copyright 2025-2026 Neo Mambi, LLC. Licensed under the
[Apache License, Version 2.0](LICENSE).

Maintainer: OrelvisL &lt;orelvis15@gmail.com&gt; — Neo Mambí, https://neomambi.com
