# Vyperia App Cloner

Make a second copy of an Android app and use another account. Each copy has its own login, settings and app data.

## Use it

1. Install the APK and open **App Cloner**.
2. Tap **Set up clone space** and finish Android's setup screen.
3. Open **Add apps**, choose an app and tap **Clone**.
4. Open the new copy and sign in with another account.
5. Tap a clone and choose **Add to home screen**, or drag its icon from your launcher's Work apps.

Supports Android 9 and newer. No root, Shizuku, ads or sign-up required. English and Bulgarian are included; the initial language follows the phone.

If Android asks to allow installations from App Cloner, allow it for the copy inside the work profile, then return to finish cloning.

## What to expect

- Android normally allows one extra copy of each app in the work profile. This is not an unlimited-clone emulator.
- The phone needs work profile support and an available work profile slot. An existing work profile is never replaced.
- Copies keep the original app signature. Single and split APK installations are supported.
- App updates are shared between copies. App data and logins are separate.
- A separate profile does not guarantee that a service treats it as another device, allows another account, or supports every feature.
- Home screen shortcut support depends on the launcher. Work apps can also appear in the app drawer or a Work folder.
- Resetting or removing a clone affects that copy. Removing the work profile deletes all clone data.
- Pause the Work profile from Android's quick settings to stop all clones together.

## Build

Use JDK 17 and Android SDK 35. Run `./gradlew :app:lintDebug :app:assembleDebug`.

For a signed release, set `CLONER_KEYSTORE`, `CLONER_STORE_PASS` and `CLONER_KEY_PASS`. The key alias is `app-cloner`. Run `./gradlew :app:lintRelease :app:assembleRelease`. Keep the signing key private and use the same key for updates.

You can also build a signed APK directly with the Android SDK tools, without Gradle downloads: set `JAVA_HOME`, `ANDROID_HOME` and the three signing settings, then run `python3 scripts/build-apk.py`. The APK and SHA-256 checksum are written to `release/`.

App cloning works entirely on the phone. The app does not request internet access or send app/account data to a server.

Android references: [work profile isolation](https://source.android.com/docs/devices/admin/managed-profiles), [profile provisioning](https://developer.android.com/reference/android/app/admin/DevicePolicyManager#ACTION_PROVISION_MANAGED_PROFILE), [APK installation sessions](https://developer.android.com/reference/android/content/pm/PackageInstaller.Session), [home screen shortcuts](https://developer.android.com/develop/ui/views/launch/shortcuts/creating-shortcuts#pinned).
