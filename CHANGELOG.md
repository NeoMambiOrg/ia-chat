# Changelog

All notable changes to IA Chat are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versions are the
store versions (`versionName` and, in brackets, `versionCode`).

## [Unreleased]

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

[Unreleased]: https://github.com/NeoMambiOrg/ia-chat/compare/v1.4.0...HEAD
[1.4.0]: https://github.com/NeoMambiOrg/ia-chat/releases/tag/v1.4.0
