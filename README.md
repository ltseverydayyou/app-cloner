# Vyperia App Cloner

Make multiple copies of an app, keep their data separate, and give each copy its own look. The default theme is midnight purple.

## Use it

1. Open **Add apps** and pick an installed app.
2. Choose **Work copy** for one normal Android copy, or **Sandbox** for several experimental copies. The dialog remembers your last choice; you can also change the default above the app list or in Settings.
3. For Work mode, follow Android's work-profile setup if needed. App Cloner remembers the app you picked and continues when the profile is ready. Use **Continue work copy setup** if setup needs another attempt. For Sandbox, enter the number of fresh copies to create.
4. Open the copy and sign in again. Use its menu to change its name/icon, add it to your home screen, or manage it.

Change a copy's name, choose a photo or letter icon, pick its tile/badge color, hide its badge, save a note, or mark it as a favorite. Pinned shortcuts update when their saved name or icon changes. Settings also include compact rows, sorting, default badges and purple accent choices.

## Copies and compatibility

- Sandbox mode has no fixed clone-count limit in App Cloner. Available storage, memory and the engine's process pool still limit how many copies can be stored or run at once.
- Each sandbox copy gets a separate virtual user and app-data directory. Sandbox copies run within the host app's Android identity; this is not a separate phone or a hardware security boundary.
- App compatibility varies. Device integrity checks, Google sign-in, notifications, native libraries and newer Android changes can prevent an app from working.
- Work profile mode supports one additional native copy per app and is the recommended starting point for Roblox, DMSS and apps that fail in Sandbox. This does not guarantee that a particular app works on every phone.
- **Make another copy** uses the same mode chooser as Add apps. From a sandbox copy's menu, **Create work copy** makes a fresh native copy or opens the existing Work copy. The sandbox copy is kept; its login and saved data are not moved automatically.
- If a work profile is paused, turn on Work apps first. If another app manages it, install apps through that manager or its Work Play Store. App Cloner does not replace or delete existing profiles. Some phones block additional work-profile setup.
- Names and icons are used in App Cloner and its pinned shortcuts. They do not rewrite the app's own branding or Android's package information.
- Resetting or deleting a copy removes that copy's login and saved data. Uninstalling App Cloner removes its sandbox copies.
- This build contains the ARM64 sandbox engine. Root and Shizuku are not required by App Cloner.

## Verified build

Version 2.0.1 fixes clone-mode selection, repeat-copy routing and the work-setup handoff. Local Android UI tests exercise Work/Sandbox choices, preserved sandbox records, setup cancellation, and fresh base/split APK handoff on simulated Android 9 and 16. Android lint and signed release builds are checked separately. On Android 16, the existing DMSS sandbox copy reached its login screen without a fatal startup crash, and a fresh Work copy launched to the DMSS agreement screen. Existing sandbox data was retained. Roblox sandbox compatibility remains unverified.

Earlier version 2.0.0 was built and passed Android lint. On a nubia NX809J running Android 16, two copies of Phone Cloner retained different language settings, switched between already-open copies, and opened independently from home-screen shortcuts. Custom names, letter icons and an imported PNG icon were also checked. This is a compatibility sample, not a claim that every app works.

## Build

Use JDK 17, Android SDK 35 and NDK 27.0.12077973.

```sh
python3 scripts/setup-sdk.py
python3 scripts/prepare-engine.py
./gradlew :app:assembleDebug :app:lintDebug
```

For a signed release, set `CLONER_KEYSTORE`, `CLONER_STORE_PASS` and `CLONER_KEY_PASS`, then run `python3 scripts/build-apk.py`. The signing key alias is `app-cloner`; use the original private signing backup to make compatible updates.

The sandbox source is pinned and checked before use. See [THIRD_PARTY.md](THIRD_PARTY.md) for attribution and local changes. Clone management stays on the phone; cloned apps use the network according to their own behavior. Upstream log sharing and its optional integrity bridge are disabled in this build.
