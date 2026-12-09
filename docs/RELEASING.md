# Releasing IA Chat

Store releases are made by the maintainers with [fastlane](https://fastlane.tools)
(Ruby 3.3, `bundle install`). Anyone can build the app from source without
any of this; see the README.

## Credentials (never in the repository)

| File (gitignored) | What |
|---|---|
| `keystore.properties` + the keystores it points to | Android signing; template in `keystore.properties.example`. Without it release builds are unsigned and the upload lanes stop. |
| `fastlane/.env` | Google Play service account path and App Store Connect API key; template in `fastlane/.env.example`. |
| `composeApp/google-services.json`, `iosApp/iosApp/GoogleService-Info.plist` | Firebase Analytics/Crashlytics for the store builds. Optional: without them the app builds and runs with analytics disabled. |

## Checklist

1. `versionCode`/`versionName` in `composeApp/build.gradle.kts` and the same
   values in `iosApp/Configuration/Config.xcconfig`
   (`CURRENT_PROJECT_VERSION`, `MARKETING_VERSION`). The `versionCode` must be
   higher than any build already uploaded to Google Play.
2. Store notes in `fastlane/release_notes/es.txt` (Spanish, at most 500
   characters) and `en.txt`.
3. A new section at the top of `CHANGELOG.md`.
4. Tests pass: `./gradlew :composeApp:testDebugUnitTest`.
5. If the release changes the LiteRT-LM runtime, the model catalogue served
   at `https://api.neomambi.com/iachat/models?v=2` must be updated first.
6. If the app needs a new Freedom Offline AI SDK release, publish the SDK
   first and bump `freedomOfflineAi` in `gradle/libs.versions.toml`.

## Lanes

| Command | What it does |
|---|---|
| `bundle exec fastlane validate` | Checks versions, signing and notes. Uploads nothing. |
| `bundle exec fastlane stores_status` | Version codes per Google Play track. |
| `bundle exec fastlane android internal` | Uploads to the internal track. |
| `bundle exec fastlane android production` | Uploads to production (subject to review). |
| `bundle exec fastlane ios signing` | App Store certificate and profile. |
| `bundle exec fastlane ios beta` | Builds and uploads to TestFlight. |

## Tag

After the stores accept the build, tag the commit that was built and push the
tag (`git tag -a v1.4.0 -m "IA Chat 1.4.0 (12)" && git push origin v1.4.0`).
The release workflow then creates the GitHub release with the notes from
`CHANGELOG.md`; that tag is the corresponding source of the store binaries.
