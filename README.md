# Langflip

Every day at a time you choose, Langflip switches your Android phone's system
language to a random one from the languages you've switched on: Italian, French,
German, Spanish, English, Mandarin, Russian and Korean. There's no escape button. You live in that
language until the next switch.

## Screens

- **Today**: today's language on a split-flap board, the next switch, and the week so far.
- **Languages**: switch each language in or out of the draw.
- **Schedule**: the time (tap it to set it exactly), the days, random or in order, and "never repeat yesterday".
- **Theme**: four palettes: Departure, Paper, Matcha and Riviera.

## Install

1. Download the latest `Langflip-x.y.z.apk` from [Releases](../../releases) and install it.
2. Grant the one-time permission from a computer with USB debugging on:

   ```sh
   adb shell pm grant io.github.antoniojf.langflip android.permission.CHANGE_CONFIGURATION
   ```

3. Open the app and tap **Open settings** to turn on **Modify system settings** for Langflip. Newer Android versions need this as well.
   (From a computer instead: `adb shell appops set io.github.antoniojf.langflip WRITE_SETTINGS allow`)
4. Tap **Check again**, then **Start Langflip**.

Updates install over the old version and keep the permission and your settings.

## Releases

Every push to `main` runs `.github/workflows/release.yml`. That workflow builds a
signed APK and publishes it as release `v1.0.<run number>`. The signing key comes
from these repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`
and `KEY_PASSWORD`.

## How the switch works

`SwitchReceiver` fires from an exact alarm at the chosen time. `Picker` chooses the
language, and `LocaleSwitcher` applies it. On Android 13 and later it uses
`LocaleManager.setSystemLocales`; on older versions it uses
`IActivityManager.updatePersistentConfiguration`. Both need `CHANGE_CONFIGURATION`.
The alarm is set again after a reboot, an app update or a clock change.
