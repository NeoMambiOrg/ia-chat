# Changelog

All notable changes to IA Chat are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versions are the
store versions (`versionName` and, in brackets, `versionCode`).

## [Unreleased]

## [1.5.0] (13) - 2026-12-10

### Added
- Models are pulled from Neo Mambí's CAVS DB model hub
  (`https://models.neomambi.com`) through the optional native client
  `com.neomambi.freedom:offline-ai-cavs` 0.2.0: verified chunks, downloads that
  resume where they stopped (also after the app is closed) and updates that
  only transfer what changed.
- Fallback order when the hub fails: Neo Mambí's direct HTTPS copy
  (`directUrl`), then Hugging Face. Every file is checked against the SHA-256
  of the app's catalogue.
- Settings → "Origen de los modelos" explains where models come from and links
  to the public hub API.

### Changed
- Freedom Offline AI SDK 0.2.0.
- Database schema 7: catalogue rows keep the SHA-256, direct URL and hub
  location. Migrated in place (chats and installed models are kept).

## [1.4.0] (12) - 2026-12-09

### Changed
- First open-source release, under the Apache License 2.0.
- The on-device AI layer (inference, downloads, model storage and import,
  embeddings, PDF text, audio capture, memory metrics) moved into the
  [Freedom Offline AI SDK](https://github.com/NeoMambiOrg/freedom-offline-ai)
  0.1.0, which the app now uses as a library.
- Firebase Analytics and Crashlytics are optional: builds without
  `google-services.json` / `GoogleService-Info.plist` run with analytics
  disabled.
- The open-source licences screen lists the SDK and links to the source code.

## [1.3.2] (11)

Last release before the source was published. Earlier history is in the
store release notes.

[Unreleased]: https://github.com/NeoMambiOrg/ia-chat/compare/v1.5.0...HEAD
[1.5.0]: https://github.com/NeoMambiOrg/ia-chat/releases/tag/v1.5.0
[1.4.0]: https://github.com/NeoMambiOrg/ia-chat/releases/tag/v1.4.0
