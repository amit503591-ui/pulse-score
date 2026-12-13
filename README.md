# PulseScore CI Sideload Keystore

This orphan branch is managed automatically by .github/workflows/android-release.yml.
It stores a non-production Android sideload keystore so every GitHub Release APK keeps the exact same signing certificate and updates in-place on Android without uninstalling.

For Google Play Console production publishing, configure ANDROID_KEYSTORE_BASE64, STORE_PASSWORD, and KEY_PASSWORD in Settings -> Secrets and variables -> Actions.
