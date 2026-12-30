# Lockit

Private app lock for Pixel phones (Android 12+, built for Android 16 / Pixel 10).
Locked apps ask for fingerprint, face, or the phone's screen-lock PIN before they show.

Design: Jetpack Compose + Material 3 Expressive (`MaterialExpressiveTheme`, expressive motion,
`LoadingIndicator`, Material shapes), wallpaper-based dynamic color, Pixel-style grouped lists,
and the phone's own Google Sans fonts when present.

## How it works

- `LockAccessibilityService` listens only for window-state changes (which app came to the front).
  It does not read screen content (`canRetrieveWindowContent=false`).
- When a locked app comes forward and isn't unlocked, it opens `LockActivity` on top.
- `LockActivity` shows the system BiometricPrompt (BIOMETRIC_WEAK | DEVICE_CREDENTIAL), so
  fingerprint, face unlock and the phone PIN/pattern/password all work.
- Unlocks are kept in memory only. Everything locks again on screen off or if the process dies.
- "Lock again" setting: immediately, after 1 min, after 5 min, or only on screen off.

## Build

Needs JDK 17+ and the Android SDK (platform 36). On Artix:

```sh
export ANDROID_HOME=$HOME/Android/Sdk
sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"
chmod +x gradlew && ./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Or push to GitHub: `.github/workflows/build.yml` builds the APK and uploads it as an artifact.

Signing: CI uses the repo secrets `LOCKIT_KEYSTORE_B64` (base64 of a .jks with alias `lockit`) and
`LOCKIT_KEYSTORE_PASSWORD`. Without them the APK is signed with the runner's throwaway debug key,
so a later build won't install over an earlier one (uninstall first). Local builds use your debug key.

## Install and turn on

```sh
adb install -r app/build/outputs/apk/release/app-release.apk
```

1. Open Lockit, pick the apps to lock.
2. Tap Turn on, then switch on "Lockit app lock" in Accessibility.
   - If the switch is greyed out ("Restricted setting"): App info > ⋮ > Allow restricted settings,
     then try again. Installing with `adb install` avoids this.
3. Optional: lock Settings too, so the service can't be switched off without you.

## Limits

- A locked app can show for a split second before the lock covers it.
- The recents thumbnail of a locked app is still visible.
- Anyone who can open Settings > Accessibility can turn Lockit off (lock Settings to prevent this).
- Advanced Protection mode on Android 16 blocks third-party accessibility services.
- Android may show a periodic "Lockit can see your screen" reminder for accessibility apps.
