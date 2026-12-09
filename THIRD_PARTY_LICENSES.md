# Third-party software

IA Chat is licensed under Apache-2.0 (see [LICENSE](LICENSE) and
[NOTICE](NOTICE)). It contains code adapted from Google AI Edge Gallery and
uses the third-party components below under their own licences. Models are
covered separately in [MODEL_TERMS.md](MODEL_TERMS.md).

## Adapted code: Google AI Edge Gallery (Apache-2.0)

IA Chat started as a port of [Google AI Edge Gallery](https://github.com/google-ai-edge/gallery)
(Copyright 2025-2026 Google LLC). Upstream has no `NOTICE` file, so there is
no upstream NOTICE text to carry forward.

| Use | Upstream revision |
|---|---|
| Original port | commit `ecb57cfd0f6d9e57038932f5f60fea3ac8bee1e4` (2026-04-23, first released in tag `1.0.16`) |
| Behaviour and fixes ported later | tags `1.0.20` (`08cb24aea343`), `1.0.21`/`1.0.22` (`69dae4a47f9b`), `1.0.23` (`9cb31cf47c21`) |

The app is a Kotlin Multiplatform rewrite; no upstream file is compiled
unchanged. Files that port upstream logic carry a header naming Google LLC,
the licence and the change. The engine, download and fallback code adapted
from upstream now lives in the
[Freedom Offline AI SDK](https://github.com/NeoMambiOrg/freedom-offline-ai),
which carries the same attribution. Files in this repository with the header:

- `composeApp/src/androidMain/.../speech/AndroidSpeechRecognizer.kt`, `AndroidSpeechSynthesizer.kt`
- `composeApp/src/commonMain/.../domain/speech/SpeechVoices.kt`
- `composeApp/src/commonMain/.../ui/chat/ChatChrome.kt`, `ChatExtras.kt`, `ChatViewModel.kt`, `LiveMetrics.kt`
- `composeApp/src/commonMain/.../ui/design/Chrome.kt`
- `iosApp/iosApp/BackgroundDownloadBridge.swift`

When you port code or a fix from AI Edge Gallery, add the same header to the
file and name the upstream tag or commit in the commit message.

## Other components

| Group | Where the full list and texts are | Licences |
|---|---|---|
| Freedom Offline AI SDK `com.neomambi.freedom:offline-ai` | this list and the SDK's `THIRD_PARTY_LICENSES.md` | Apache-2.0 |
| Gradle/Maven dependencies (Android and the Kotlin/Native side of iOS) | generated `composeApp/src/commonMain/composeResources/files/licenses/libraries.json` | Mostly Apache-2.0; Android SDK License (Google proprietary) for Play services, Firebase and TFLite in Play services; Bouncy Castle (MIT-style); BSD-3-Clause (protobuf-javalite); MIT (slf4j, checker-qual) |
| LiteRT-LM 0.18.1 native runtime | Android: `THIRD_PARTY_NOTICE.txt` in the AAR; iOS: `third_party_licenses.bundle` in `CLiteRTLM.xcframework`; both shipped in the app as `litert_lm_notice.txt` | Apache-2.0 plus the notices of its bundled components (Apache-2.0, BSD, MIT, MPL-2.0, zlib, ICU, BoringSSL, Unicode, …) |
| MediaPipe Tasks 1.1.1 native libraries (Android) | `mediapipe_notice.txt` | Apache-2.0 plus bundled component notices |
| PdfBox-Android 2.0.27.0 and its bundled Liberation Sans font | `pdfbox_android_notice.txt` | Apache-2.0 (with NOTICE), Adobe AFM/CMap terms, SIL OFL-1.1 (font) |
| iOS Swift packages (`Package.resolved`): LiteRT-LM, firebase-ios-sdk, GoogleAppMeasurement, GoogleDataTransport, GoogleUtilities, Promises, nanopb, … | `extra_libraries.json` | Apache-2.0; nanopb zlib. GoogleAppMeasurement is a closed binary; Google Analytics terms apply when Firebase is configured |
| Native code inside libraries | SQLite (`androidx.sqlite:sqlite-bundled`), Skia (`org.jetbrains.skiko`, iOS) | public domain; BSD-3-Clause |
| Icons | `composeApp/src/commonMain/kotlin/com/neomambi/iachat/ui/icons/LICENSE.txt` | Lucide ISC, Feather MIT |

## How the notices reach users

The app works offline, so it ships its notices: **Ajustes → Legal → Licencias
de código abierto** (`LicensesScreen.kt`) reads only the files bundled under
`composeApp/src/<set>/composeResources/files/licenses/`:

| File | Source set | Content |
|---|---|---|
| `NOTICE.txt` | commonMain | Licence, source link, AI Edge Gallery attribution, no-endorsement line |
| `extra_libraries.json` | commonMain | Hand-kept entries (AI Edge Gallery, LiteRT-LM, MediaPipe, PdfBox, icons, SQLite, Skia, Swift packages) |
| `libraries.json` | commonMain | Generated list of Gradle dependencies with licence texts |
| `litert_lm_notice.txt` | androidMain and iosMain | LiteRT-LM notice of that platform's binary |
| `mediapipe_notice.txt`, `pdfbox_android_notice.txt` | androidMain | Android-only libraries |

## Keeping it current

After any dependency change:

```sh
./gradlew :composeApp:exportLibraryDefinitions          # rewrites libraries.json
python3 -I scripts/update_litert_lm_notices.py --version <v> \
  --aar <gradle cache>/litertlm-android-<v>.aar \
  --ios-framework <DerivedData>/SourcePackages/artifacts/litert-lm/CLiteRTLM/CLiteRTLM.xcframework/ios-arm64/CLiteRTLM.framework
```

Then update `extra_libraries.json` by hand (Swift package versions from
`Package.resolved`, MediaPipe and PdfBox notices). The export is not wired into
the build on purpose: the committed files are what iOS and offline builds
read, and a diff in review shows licence changes.
