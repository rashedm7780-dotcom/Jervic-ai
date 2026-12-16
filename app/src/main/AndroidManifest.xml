# JARVIS AI Android project — background listening edition

This Android Studio project packages the JARVIS HTML UI and adds a native Android microphone foreground service.

## Build from a phone with GitHub Actions
1. Create a GitHub repository.
2. Extract this ZIP and upload all project contents to the repository root, including `.github/workflows/build-apk.yml`.
3. Open the repository's Actions tab.
4. Run **Build JARVIS APK**.
5. Download the `JARVIS-AI-debug-APK` artifact from the completed workflow run.
6. Extract the artifact ZIP and install `app-debug.apk`.

## Enable background listening
1. Install and open JARVIS.
2. Grant microphone and notification permissions.
3. Tap **🌙 Background Always On** while JARVIS is visible.
4. A persistent notification indicates the microphone foreground service is active.
5. Say a supported app command such as "YouTube", "WhatsApp", "Facebook", "Chrome", "Maps", or "Gmail".
6. Tap **🔕 Turn Off Always On** to stop the service.

## Important Android limitations
- This is continuous speech recognition, not a dedicated low-power hotword engine. It does not specifically wait for "Hey Jarvis"; recognized app names can trigger launches.
- Android requires microphone foreground services to be started while the app is visible and with microphone permission granted. It cannot silently start microphone use from the background.
- Some Android manufacturers aggressively stop background processes. Battery optimization settings may need adjustment, but behavior still varies by device and OS version.
- Speech recognition availability and screen-off behavior depend on the device's installed speech recognition provider and Android version. Test on the target phone.
- Microphone use is indicated by Android's system privacy indicator and the ongoing notification. Stop listening when not needed.
- This source project is not a compiled APK; GitHub Actions builds the APK in the cloud.
