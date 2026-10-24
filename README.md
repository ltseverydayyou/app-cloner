# Vyperia App Cloner

Make multiple copies of an app, keep their data separate, and give each copy its own look. The default theme is midnight purple.

## Use it

1. Open **Add apps** and pick an installed app.
2. Enter how many fresh copies you want and tap **Create copies**.
3. Open a copy and sign in with the account you want to use.
4. Use its menu for **Name & icon**, **Add to home screen**, **Make another copy**, **Stop**, **Reset**, or **Delete**.

Change a copy's name, choose a photo or letter icon, pick its tile/badge color, hide its badge, save a note, or mark it as a favorite. Pinned shortcuts update when their saved name or icon changes. Settings also include compact rows, sorting, default badges and purple accent choices.

## Copies and compatibility

- Sandbox mode has no fixed clone-count limit in App Cloner. Available storage, memory and the engine's process pool still limit how many copies can be stored or run at once.
- Each sandbox copy gets a separate virtual user and app-data directory. Sandbox copies run within the host app's Android identity; this is not a separate phone or a hardware security boundary.
- App compatibility varies. Device integrity checks, Google sign-in, notifications, native libraries and newer Android changes can prevent an app from working.
- Work profile mode remains available for one additional native copy per app. Existing work-profile copies and their old shortcuts are retained during updates.
- Names and icons are used in App Cloner and its pinned shortcuts. They do not rewrite the app's own branding or Android's package information.
- Resetting or deleting a copy removes that copy's login and saved data. Uninstalling App Cloner removes its sandbox copies.
- This build contains the ARM64 sandbox engine. Root and Shizuku are not required by App Cloner.

## Verified build

Version 2.0.0 was built and passed Android lint. On a nubia NX809J running Android 16, two copies of Phone Cloner retained different language settings, switched between already-open copies, and opened independently from home-screen shortcuts. Custom names, letter icons and an imported PNG icon were also checked. This is a compatibility sample, not a claim that every app works.

## Build

Use JDK 17, Android SDK 35 and NDK 27.0.12077973.

```sh
python3 scripts/setup-sdk.py
python3 scripts/prepare-engine.py
./gradlew :app:assembleDebug :app:lintDebug
```

For a signed release, set `CLONER_KEYSTORE`, `CLONER_STORE_PASS` and `CLONER_KEY_PASS`, then run `python3 scripts/build-apk.py`. The signing key alias is `app-cloner`; use the original private signing backup to make compatible updates.

The sandbox source is pinned and checked before use. See [THIRD_PARTY.md](THIRD_PARTY.md) for attribution and local changes. Clone management stays on the phone; cloned apps use the network according to their own behavior. Upstream log sharing and its optional integrity bridge are disabled in this build.
