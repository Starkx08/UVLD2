# Universal Video Link Detector (UVLD)

Android WebView browser prototype that detects common direct video URLs and lets you copy them.

## Build using GitHub from an Android phone
1. Create a GitHub repository named `UVLD` (or use your empty existing repository).
2. Upload the **contents of this ZIP** to the repository root, not the enclosing `UVLD` folder.
3. Commit the files to the `main` branch.
4. Open the repository's **Actions** tab and select **Build UVLD APK**.
5. Wait for the workflow to finish successfully.
6. Open the successful run and download the `UVLD-debug-apk` artifact.
7. Extract that artifact ZIP and install `app-debug.apk` on your Android phone. Allow installation from your browser/files app if Android asks.

## Limitations
This is a starter implementation, not a universal extractor. It scans HTML video/source elements and network requests with common video extensions (MP4, M3U8, MPD, WebM, M4V, MOV, TS, OGV). DRM-protected streams, encrypted streams, blob URLs, Media Source Extensions, signed/short-lived URLs, and site-specific playback systems may not expose a reusable direct URL. The app does not download or store videos. Use it only with content you are authorized to access.

The workflow intentionally does not use `android-actions/setup-android@v3`; that action was the source of the earlier sdkmanager setup error. GitHub's Ubuntu runner provides the Android SDK environment.
