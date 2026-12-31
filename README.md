# Lockit

A small, private app lock for Pixel phones. Pick apps like Instagram, and opening them asks for your
fingerprint, face or screen-lock PIN first.

Built to feel like a stock Pixel app: Jetpack Compose, Material 3 with Expressive-style shapes, wallpaper-based dynamic
color, Pixel-style grouped settings lists, and the phone's own Google Sans font when it's there.

- Android 12+ (built for Android 16)
- No internet permission, no analytics, no accounts. Nothing leaves the phone.
- Free and open source under the Apache License 2.0.

## How it works

| Part | What it does |
| --- | --- |
| `LockAccessibilityService` | Listens only for "a new window came to the front" events to learn which app opened. It can't read screen content (`canRetrieveWindowContent="false"`). |
| `LockActivity` | Covers a locked app and shows the system biometric prompt (fingerprint, face, or the phone's PIN/pattern/password). |
| `LockSession` | Remembers unlocked apps in memory only. Everything locks again when the screen turns off or the app is killed. |
| `Prefs` | Stores the list of locked apps and your settings on the device (backup disabled). |

"Lock again" can be set to immediately, after 1 minute, after 5 minutes, or only when the screen turns off.

## Install

On your phone, download `lockit.apk` from the [latest release](../../releases/latest) and open it.

Google Play Protect may block it ("App blocked to protect your device"), because Lockit uses an
accessibility service. Two ways around that:

- **From a Windows PC with adb (recommended):** install
  [SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools), turn on
  USB debugging on the phone (Settings > About phone > tap Build number 7 times, then
  Settings > System > Developer options > USB debugging), plug the phone in, and run in the
  platform-tools folder:

  ```powershell
  .\adb.exe install -r lockit.apk
  ```

- **On the phone:** Play Store > profile picture > Play Protect > ⚙ > turn off
  "Scan apps with Play Protect", install, then turn it back on.

Then:

1. Open Lockit and pick the apps to lock.
2. Tap **Turn on** and switch on **Lockit app lock** in Accessibility.
   If the switch is greyed out ("Restricted setting"), open App info > ⋮ > **Allow restricted settings**
   and try again. Installing with adb avoids this.
3. Optional: lock **Settings** too, so nobody can switch Lockit off without you.

## Build it yourself (Windows)

Install [Android Studio](https://developer.android.com/studio), open this folder, and pick
**Build > Generate App Bundles or APKs > Generate APKs**. Or from PowerShell, with JDK 17+ and
`ANDROID_HOME` set:

```powershell
.\gradlew.bat assembleRelease
# app\build\outputs\apk\release\app-release.apk
```

### Signing

GitHub Actions signs with a key from two repository secrets, if you add them:

- `LOCKIT_KEYSTORE_B64`: the `.jks` file, base64-encoded (key alias `lockit`)
- `LOCKIT_KEYSTORE_PASSWORD`: its password

Without them the APK is signed with a throwaway debug key, so a newer build won't install over an
older one (uninstall first). Keystores are git-ignored and never committed.

## Battery

Lockit does no background work of its own: no polling, timers, wake locks, foreground service or
network. Android hands it a small event only when a new window comes to the front, it compares one
package name against your list, and goes back to sleep. With no apps locked it skips even that.

## Limits

- A locked app can show for a split second before the lock covers it.
- The recent-apps thumbnail of a locked app is still visible.
- Anyone who can open Settings > Accessibility can turn Lockit off, unless Settings is locked too.
- Android 16's Advanced Protection mode blocks third-party accessibility services.

## License

Apache License 2.0. See [LICENSE](LICENSE).
