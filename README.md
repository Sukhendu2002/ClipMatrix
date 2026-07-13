# ClipMatrix

ClipMatrix is an Android application for customizing what appears on the **Glyph Matrix of the Nothing Phone (4a) Pro**. It combines clock, charging, notification, music, and animated pet experiences in one configurable app instead of presenting itself as a single-purpose Glyph Toy.

<p align="center">
  <img src="docs/images/app/landing-page.png" width="360" alt="ClipMatrix landing page showing puppy, clock, charging, alert, and music Glyph Matrix previews" />
</p>

## Compatibility

ClipMatrix is built exclusively for the **Nothing Phone (4a) Pro** (`A069P`) running a supported Nothing OS build. The app checks the device model at runtime and shows an unsupported-device screen everywhere else.

## Features

### Clock

- Stacked hour and minute display
- System, 12-hour, and 24-hour formats
- Always returns as the fallback when no higher-priority state is active

### Charging

- Configurable battery milestones
- Circular charging progress indicator
- Adjustable display duration and brightness
- Clean, compact 100% charge face

### Notifications and calls

- Counts notifications from user-selected applications
- Adjustable display duration and brightness
- Configurable face priority
- Concerned puppy reaction for an active call or five or more selected notifications

### Music

- Live audio waveform on the Glyph Matrix
- YouTube Music and Spotify source controls
- Adjustable frame rate and brightness
- Audio samples are analyzed in memory and are not stored

### Animated puppy

- Random appearances with separate minimum and maximum wait times
- Adjustable stay duration and brightness
- Slow, visible blink and wink animations
- Looks left and right while playful
- Concerned expression for calls or notification overload
- Angry expression below 15% battery

### Companion application

- Hardware-style previews for every face
- Automatic preference saving
- Per-app notification selection
- Nothing Phone (4a) Pro compatibility gate
- Direct shortcut to the Nothing Glyph Matrix activation screen

## Download and install

1. Open the [latest ClipMatrix release](https://github.com/Sukhendu2002/ClipMatrix/releases/latest).
2. Download the APK listed under **Assets**.
3. Allow APK installation from your browser or file manager when Android asks.
4. Install and open ClipMatrix.
5. Grant notification access and audio permission for the related features.
6. Tap **Activate Toy** and select ClipMatrix in Nothing Settings.

> Nothing OS currently lists third-party Glyph Matrix applications inside its **Always-on Glyph Toy** settings screen. ClipMatrix uses that system integration point, but the application itself provides a multi-face Glyph Matrix customization experience.

## Build from source

### Requirements

- Android Studio with Android 16 / API 36.1 installed
- Android Studio's bundled JDK
- A Nothing Phone (4a) Pro for physical Glyph Matrix testing
- Android Debug Bridge (`adb`) for command-line installation

### Build

```bash
git clone https://github.com/Sukhendu2002/ClipMatrix.git
cd ClipMatrix
./gradlew assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Install on a connected phone

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then open ClipMatrix and use **Activate Toy** to select it in Nothing Settings.

### Verify the project

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

## Permissions

| Permission or access | Purpose |
|---|---|
| Nothing Glyph permission | Render ClipMatrix faces on the Glyph Matrix |
| Notification access | Count selected notifications, detect calls, and observe supported media sessions |
| Record audio | Generate the live music waveform; audio is not stored |

## Project structure

```text
app/libs/                  Nothing Glyph Matrix SDK AAR and vendor license
app/src/main/              Kotlin source and Android resources
docs/images/app/           Application screenshots
docs/images/glyph/         Glyph face design references
docs/images/puppy/         Puppy source frames and previews
docs/ClipMatrix_PRD.md     Product and architecture notes
```

## Glyph Matrix SDK terms

The vendor SDK is stored at `app/libs/glyph-matrix-sdk-2.0.aar` and remains governed by Nothing Technology Limited's separate terms in [`app/libs/GLYPH_SDK_LICENSE.md`](app/libs/GLYPH_SDK_LICENSE.md), including its commercial-use and redistribution restrictions. That agreement is not a license for ClipMatrix itself.
