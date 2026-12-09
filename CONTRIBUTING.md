# Contributing to IA Chat

Thank you for helping. IA Chat is built for people who need software that
works offline and respects their privacy; contributions that make it more
reliable on low-end phones and bad networks are especially welcome.

## Ways to help

- Report bugs and request features with the issue templates.
- Improve documentation and examples.
- Send pull requests: bug fixes, tests, performance, accessibility,
  translations.
- Security problems: **do not open an issue**; follow [SECURITY.md](SECURITY.md).

## Before you start

For anything bigger than a small fix, open an issue first so we can agree on
the approach. Keep pull requests focused on one change.

## Development setup

See [Building](README.md#building). You do not need any Firebase file,
keystore or store credential to build, run and test the app.

To change the SDK at the same time, clone
[freedom-offline-ai](https://github.com/NeoMambiOrg/freedom-offline-ai) next to
this repository and build with `-PfreedomOfflineAi.local=true`. SDK changes go
to the SDK repository as their own pull request.

The interface is in Spanish (Cuban users first). Keep new UI texts in Spanish,
short and plain; code, comments and documentation are in English.

## Pull request checklist

- The build and tests pass locally (`./gradlew :composeApp:testDebugUnitTest`).
- New behaviour has tests where practical.
- Public API changes are documented (KDoc and README) and noted in
  `CHANGELOG.md` under **Unreleased**.
- Code comments and documentation are in English.
- No secrets, personal data, signing files or service configuration files
  (`google-services.json`, keystores, `.env`) are included.
- New source files start with the licence header:

  ```kotlin
  // SPDX-License-Identifier: Apache-2.0
  // Copyright 2025-2026 Neo Mambi, LLC and contributors
  ```

- Code ported from an upstream project keeps its copyright notice and says so
  in a header, and the commit message names the upstream commit or tag.

Follow the [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
(`kotlin.code.style=official`).

## Developer Certificate of Origin

We use the [Developer Certificate of Origin](https://developercertificate.org/)
(DCO) instead of a contributor licence agreement. By signing off a commit you
certify that you wrote it or otherwise have the right to submit it under the
project's licence (Apache-2.0). Add a `Signed-off-by` line to every commit:

```bash
git commit -s -m "Fix resume of interrupted downloads"
```

which appends `Signed-off-by: Your Name <you@example.com>` using your Git
identity. Pull requests with unsigned commits cannot be merged.

## Code of Conduct

Everyone taking part follows our [Code of Conduct](CODE_OF_CONDUCT.md).
