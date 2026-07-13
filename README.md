# ClipMatrix

A customizable Always-on Glyph Toy for the **Nothing Phone (4a) Pro** (`A069P`). ClipMatrix keeps a clock on the 13 × 13 Glyph Matrix, then temporarily switches to useful or expressive faces when something needs attention.

![Animated puppy eyes](docs/images/puppy/glyph_pet_eyes_cat_blink_preview.png)

## Features

- Stacked digital clock with system, 12-hour, and 24-hour formats
- Charging milestones, progress ring, and full-charge face
- Notification counts from selected apps
- Live music waveform for supported players
- Animated puppy with configurable timing, duration, and brightness
  - Playful while idle
  - Concerned during calls or after five selected notifications
  - Angry below 15% battery
- Runtime device check that blocks unsupported phones

## Requirements

- Nothing Phone (4a) Pro
- Nothing OS with Glyph Matrix SDK support
- Android Studio with the Android 16 / API 36 SDK
- Notification access for notification, call, and media awareness
- Microphone permission for the music visualizer

## Build

```bash
./gradlew assembleDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open ClipMatrix and select **Activate Toy**, then choose ClipMatrix as the Always-on Glyph Toy in Nothing Settings.

## Project structure

```text
app/libs/                  Nothing Glyph Matrix SDK AAR and its license
docs/images/glyph/         Glyph face design references
docs/images/puppy/         Puppy source frames and previews
docs/ClipMatrix_PRD.md     Product and architecture notes
app/src/main/              Android application source and resources
```

## Glyph Matrix SDK

The vendor SDK is stored at `app/libs/glyph-matrix-sdk-2.0.aar`. It remains governed by Nothing Technology Limited's separate terms in [`app/libs/GLYPH_SDK_LICENSE.md`](app/libs/GLYPH_SDK_LICENSE.md), including its commercial-use restrictions. The SDK license is not the license for ClipMatrix itself.
