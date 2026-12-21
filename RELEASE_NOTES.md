## Vyperia App Cloner 2.0.1

- Choose Work copy or Sandbox when you pick an app. The last choice is remembered, with the default visible above Add apps and in Settings.
- Fixed Make another copy ignoring Work mode and always making sandbox copies.
- Added Create work copy to sandbox-copy menus. It keeps the sandbox copy and its data; the new Work copy starts with fresh data. An existing Work copy keeps its login and saved data.
- Work-profile setup remembers the selected app and continues when the profile is ready. Paused or separately managed profiles show a useful message.
- Corrected an Android 13+ language-query identity error seen in DMSS sandbox startup, without requesting privileged locale access or changing another app's language.
- Sandbox package metadata keeps services without optional metadata and preserves the original application process name.
- Failed Android installations no longer show a successful-copy screen.

Android 9+ and ARM64 remain required. Work mode supports one extra native copy per app. Sandbox remains experimental, and some apps may still need Work mode.

The local regression suite passes 22 tests, including Android 9/16 UI checks. Physical-phone verification is recorded in the project README.

Physical check on Android 16: the existing DMSS sandbox copy reached login, and the new Work copy launched. Roblox sandbox compatibility is still unverified.
