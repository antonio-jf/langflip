# Langflip

Android app (Kotlin + Jetpack Compose) that switches the phone's system language every
morning to a random one from the languages the user has switched on.

## How changes land

- Never push to `main`. Work on a branch and open a pull request into `main`.
- The **PR check** workflow (`.github/workflows/pr.yml`) builds every PR and attaches a
  test APK to the run. It must pass before merging.
- Merging into `main` runs **Build and release** (`.github/workflows/release.yml`). That
  builds a signed APK and publishes release `v1.0.<run number>`.
- Antonio reviews and merges PRs himself, unless he says otherwise.

## Building

The session can't build locally: the Android SDK and Maven hosts aren't reachable from it.
GitHub Actions does all the building, so check the PR check's logs when a change might not
compile.

## Signing

Release builds are signed with the key in the `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS` and `KEY_PASSWORD` repo secrets. PR builds use the debug key, so test APKs from
PRs won't install over a release build. Uninstall the release first, or use a second phone.
