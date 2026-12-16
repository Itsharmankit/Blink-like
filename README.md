# Blink Like

Like Instagram posts and Reels by blinking twice.

**[⬇ Download Blink Like for Android (APK, 19 MB)](https://github.com/Itsharmankit/Blink-like/releases/latest/download/BlinkLike-1.0.apk)** · [All releases](https://github.com/Itsharmankit/Blink-like/releases) · [How to install](#install-the-apk)

Blink Like watches your eyes with the front camera while Instagram is open. When you blink twice quickly, it double-taps the middle of the screen, which is Instagram's own "like" gesture.

- Face detection runs on your phone with Google ML Kit. The app has **no internet permission**, so nothing the camera sees can leave your phone.
- The camera is on **only while Instagram is in front and the screen is on**. It turns off within half a second when you leave Instagram or the screen turns off.
- **Blink once** to swipe to the next post or Reel. The swipe comes 0.4 seconds after the blink, once it's clear it isn't a double blink. Natural blinks count too, so pause from the notification when you want to stay on a post.
- A one-eye wink or keeping your eyes closed doesn't count. A like needs two quick blinks within 0.4 seconds.
- **Pause and resume from the notification** without leaving Instagram.
- Only the biggest face in view counts, so someone looking over your shoulder can't like posts for you.

## Download

Open this page on your Android phone and tap:

**[⬇ Download BlinkLike-1.0.apk (19 MB)](https://github.com/Itsharmankit/Blink-like/releases/latest/download/BlinkLike-1.0.apk)**

The download starts right away. You can also open the [latest release page](https://github.com/Itsharmankit/Blink-like/releases/latest) and tap **BlinkLike-1.0.apk** under **Assets**. Don't use **Code → Download ZIP** or the "Source code" files: those are the code, not the app.

Works on Android 10 or newer, on any phone with a front camera (ARM phones, which is nearly all of them). It doesn't work on iPhone.

### Install the APK

1. Open the downloaded `BlinkLike-1.0.apk` on your phone, from the download notification or the **Downloads** folder.
2. If Android asks, allow your browser or file manager to **install unknown apps**.
3. If Chrome says the file "can harm your device", or **Play Protect** shows a warning, tap **Download anyway** / **More details → Install anyway**. Android shows these warnings for every app installed from outside the Play Store. Blink Like has no internet permission and collects no data.
4. Continue with [Set up on the phone](#set-up-on-the-phone).

**Updating:** install the new APK over the old one. Your settings are kept, but the update stops Blink Like: open it and tap the circle to turn it on again.

## Build it yourself

You need Android Studio, or the Android SDK on its own. Gradle runs on JDK 25 and downloads it by itself if you don't have it.

1. Open the project in Android Studio, or create `local.properties` with the path to your SDK:
   ```
   sdk.dir=/path/to/Android/Sdk
   ```
2. Build and install a debug version:
   ```
   ./gradlew installDebug
   ```
   Or build with `./gradlew assembleDebug` and install `app/build/outputs/apk/debug/app-debug.apk`.

### Release build

`./gradlew assembleRelease` makes the small release APK in `app/build/outputs/apk/release/`. It shrinks unused code with R8 (`app/proguard-rules.pro` keeps the parts ML Kit needs) and includes only ARM phone libraries.

To sign it, create `keystore.properties` in the project folder:
```
storeFile=/path/to/your-key.jks
storePassword=...
keyAlias=...
keyPassword=...
```
`storeFile` can be a full path or a path relative to the project folder. Use forward slashes, even on Windows (`C:/keys/my-key.jks`): in this file a backslash is an escape character, so `C:\keys\my-key.jks` would be read as `C:keysmy-key.jks`.

Without that file, the release APK is unsigned and won't install. Never commit the key or this file; `.gitignore` already excludes them.

An APK signed with your own key can't update one signed with another key, including the official release. Uninstall the old version first.

For each new release, raise `versionCode` (and `versionName`) in `app/build.gradle.kts`. Android won't install an update with the same or a lower `versionCode`.

## Set up on the phone

1. Open **Blink Like** and tap the circle. Allow the camera and notifications.
2. Tap the circle again. Android opens the Accessibility settings: turn on **Blink Like** there. This lets the app tap the screen for you.
   - On Android 13 and newer, the switch may be greyed out because the app wasn't installed from an app store. Go to **Settings > Apps > Blink Like**, open the **⋮** menu and choose **Allow restricted settings**, then try again.
3. Go back to Blink Like and tap the circle. It turns **ON**.

## Use

- Open Instagram and blink twice on a post or Reel to like it.
- Blink once to go to the next post or Reel.
- In the app, the circle does the next thing: **OFF** → tap to turn on, **ON** → tap to stop, **Paused** → tap to resume.
- In the notification:
  - **Pause** turns the camera off without leaving Instagram. The app shows "Paused" until you resume. If you swiped the notification away, open Blink Like and tap the circle to resume.
  - **Resume** turns it back on.
  - **Stop** shuts Blink Like down. To turn it on again, open the app and tap the circle.
- After the phone restarts, open Blink Like and tap the circle once. Android doesn't let camera apps start by themselves in the background.

## Troubleshooting

| Problem | Fix |
|---|---|
| The Accessibility switch is greyed out | **Settings > Apps > Blink Like > ⋮ > Allow restricted settings**, then try again. |
| "Auto-tap: tap to turn on" shows again | Android turns accessibility services off when an app is force-stopped (for example "Force stop" in app settings, or some phones' cleaner and battery tools). Tap the row and turn **Blink Like** on again. |
| Blink Like is ON but nothing is liked | Check that the notification says "ready", not "paused". If you swiped the notification away, open Blink Like: if it says "Paused", tap the circle to resume. Keep your face in front of the front camera in good light, and blink both eyes twice quickly. |
| It stopped working after a restart | Open Blink Like and tap the circle once. |
| Play Protect or Chrome warns about the APK | This is normal for apps from outside the Play Store. See [Install the APK](#install-the-apk). |

## Limits

- The tap goes to the center of the screen. On Reels and posts whose photo fills the middle of the screen it lands on the photo. If the middle of the screen shows a caption or a button instead, the tap can hit that.
- A double-tap never unlikes a post: Instagram's double-tap only likes.
- If two faces of about the same size are close to the camera, likes may not happen. The app starts counting blinks again each time the biggest face changes, so it never mixes the blinks of two people.
- Liking automatically may go against Instagram's terms of use. Use it at your own risk.

## Technology

| Part | Technology |
|---|---|
| Language | Kotlin |
| Platform | Android SDK: min 29 (Android 10), target 36, compile 37 |
| Build | Gradle 9.9.3 with Android Gradle Plugin 9.5.3; R8 for shrinking |
| Camera | [CameraX](https://developer.android.com/media/camera/camerax) 1.6.2: `ImageAnalysis` at 480×360, keeping only the latest frame |
| Face and eye detection | [Google ML Kit Face Detection](https://developers.google.com/ml-kit/vision/face-detection) 16.1.7, the bundled on-device model with eye-open probabilities and face tracking |
| Background work | Foreground service (camera type) built on AndroidX `LifecycleService` 2.11.1; `PowerManager` to keep the camera off while the screen is off |
| Tapping | Android Accessibility Service: `dispatchGesture` for the double-tap, `rootInActiveWindow` to check that Instagram is in front |
| Icon and starting animation | Adaptive icon with a themed (monochrome) version; Android 12+ system splash screen with an `AnimatedVectorDrawable` (the eye blinks twice, then the heart pops) |
| Tests | JUnit 4.13.2 unit tests for the blink detection logic |

No internet, no analytics, no third-party servers: everything runs on the phone.

## How it works

| File | Job |
|---|---|
| `BlinkService.kt` | Foreground service: opens the front camera while Instagram is in front and the screen is on, runs ML Kit face detection on the biggest face, and handles Pause/Resume/Stop |
| `BlinkCounter.kt` | Turns "how open are the eyes" readings into double-blink events (unit-tested) |
| `TapService.kt` | Accessibility service: checks which app is in front and performs the double-tap |
| `MainActivity.kt` | The one-circle screen for setup, ON/OFF and resume |

Run the tests with `./gradlew testDebugUnitTest`.

## License

[MIT](LICENSE): free to use, change and share, as long as the license notice stays with it. Google ML Kit, CameraX and the other libraries keep their own licenses.
