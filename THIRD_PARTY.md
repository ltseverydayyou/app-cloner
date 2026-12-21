# Sandbox engine

The multi-clone engine uses [BlackBox Reborn](https://github.com/fdavids77/BlackBoxReborn), pinned to commit `7b86a9d62a974650e0659825758931cd91140827`.

Its checked-in LICENSE is Apache-2.0. The complete upstream source and license are downloaded by `scripts/prepare-engine.py`; the pinned archive is verified with SHA-256 before use. The upstream license is also included with the application assets.

Local adaptations remove upstream log sharing and the optional integrity bridge, restrict the requested permissions, use a native launch layout, connect the engine to App Cloner, and restore Android 13+ manifest component parsing. The compatibility parser reconstructs activities, intent filters, services, receivers and providers from package metadata and the compiled manifest, including installed split-APK paths. Additional compatibility patches retain services without optional metadata, preserve declared process names, and translate a guest's own Android 13+ locale-read request to the host identity. Locale queries for other packages and language-setting writes are left to Android. The preparation script records these adaptations and allows the same source to be rebuilt.

AndroidX Core, BlackReflection and FreeReflection retain their respective upstream licenses.
