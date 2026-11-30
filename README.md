# Hz Toggle

A tiny Android app for Samsung Galaxy phones that:

- **keeps 120Hz while power saving is on** (One UI normally forces 60Hz), and
- **switches the screen resolution between HD+ and FHD+**.

No root, no ads, no tracking. It needs one permission that you grant once from a computer over ADB.

Tested on a Galaxy S25 (SM-S931B) running One UI 8 / Android 16. Other Galaxy models may use
different settings; see [How it works](#how-it-works).

## Features

| Control | What it does |
| --- | --- |
| **120Hz in power saving** switch | On: power saving keeps Adaptive refresh (up to 120Hz). Off: power saving limits the screen to 60Hz again, as Samsung ships it. |
| **Resolution** button | Switches between FHD+ (1080×2340) and HD+ (720×1560). The layout keeps the same size. |
| Quick settings tiles | **120Hz in PSM** and **Resolution**, the same two controls from the notification shade. |

Power saving's other savings (CPU limit, dimmer screen, background limits) still apply.

## Requirements

- A Samsung Galaxy phone on Android 14 or newer.
- A computer with [Android platform-tools](https://developer.android.com/tools/releases/platform-tools)
  (`adb`) installed.
- USB debugging turned on: Settings → About phone → Software information → tap **Build number**
  seven times, then Settings → Developer options → **USB debugging**.

To build it yourself you also need JDK 17+ and the Android SDK (Android Studio installs both).

## Install

1. Build the APK:

   ```bash
   ./gradlew :app:assembleDebug
   ```

   It is written to `app/build/outputs/apk/debug/app-debug.apk`. Create `local.properties` with
   `sdk.dir=/path/to/Android/sdk` first if Gradle can't find your SDK.

2. Connect the phone by USB, accept the "Allow USB debugging?" prompt, then install:

   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

3. Grant the permission. This is the step that lets the app change system settings:

   ```bash
   adb shell pm grant dev.hztoggle android.permission.WRITE_SECURE_SETTINGS
   ```

   You only need to do this once. Repeat it if you uninstall and reinstall the app. Updating with
   `adb install -r` keeps the permission.

4. Open **Hz Toggle**. It should say **Ready.** If it shows the permission command instead,
   step 3 didn't go through.

## Use

- Turn on **120Hz in power saving**, then turn power saving on. Scrolling should stay smooth.
  To check, turn on Developer options → **Show refresh rate**: it should read 120 while you scroll.
- Tap the **Resolution** button to switch between HD+ and FHD+. The screen redraws for a moment.
- Optional: pull down quick settings, tap the edit (pencil) icon and drag the **120Hz in PSM** and
  **Resolution** tiles in.

## Undo everything

- Turn the **120Hz in power saving** switch off and set the resolution back to FHD+, then uninstall
  the app. Uninstalling alone leaves the last settings in place.
- If the app is already gone, the same can be done over ADB:

  ```bash
  adb shell settings put global pms_settings_refresh_rate_enabled 1
  adb shell wm size reset
  adb shell wm density reset
  ```

## How it works

**120Hz in power saving.** One UI stores power saving's refresh limit in a global setting.
The app writes two values:

| Setting | Value | Meaning |
| --- | --- | --- |
| `global pms_settings_refresh_rate_enabled` | `0` | power saving doesn't limit the refresh rate (`1` = Samsung's 60Hz limit) |
| `secure refresh_rate_mode` | `1` | Motion smoothness = Adaptive (`0` = Standard, 60Hz) |

The setting stays in place when power saving is turned off and on again, so nothing needs to run in
the background.

**Resolution.** The app calls the same system function as `adb shell wm size`
(`IWindowManager.setForcedDisplaySize`). Android hides that function from normal apps, so the app
uses [HiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) (Apache-2.0) to reach it.
Switching back to FHD+ clears the override rather than forcing the native size.

Both need `WRITE_SECURE_SETTINGS`. Android only lets you grant it over ADB, which is why step 3
exists.

## Troubleshooting

- **Back to 60Hz after changing power saving options:** changing an option on One UI's power
  saving screen (for example **Limit CPU speed to 70%**) re-applies Samsung's 60Hz limit. Toggle
  the app's switch off and on again afterwards. The CPU limit stays as you set it.
- **Still 60Hz in power saving after an update or reboot:** open the app and toggle the switch off
  and on, or tap the tile. One UI updates can reset or rename these settings.
- **"Resolution switching unavailable":** the hidden API call failed, usually after a major Android
  update. Use `adb shell wm size 720x1560` instead.
- **`adb devices` shows `unauthorized`:** unlock the phone and accept the USB debugging prompt.

## License

MIT. HiddenApiBypass is Apache-2.0.
