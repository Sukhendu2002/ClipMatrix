# Contributing to ClipMatrix

Thanks for helping improve ClipMatrix. Bug fixes, accessibility improvements, new 13 × 13 faces, documentation, and device-tested performance improvements are welcome.

## Before you start

- Search existing issues before opening a duplicate.
- Keep changes focused; one feature or fix per pull request.
- Do not commit the proprietary Glyph Matrix SDK AAR, signing keys, local SDK paths, or device logs containing personal data.
- ClipMatrix currently supports only Nothing Phone (4a) Pro (`A069P`).

## Development setup

1. Fork and clone the repository.
2. Install Android Studio, Android 16 / API 36.1, and JDK 21.
3. Download the official Glyph Matrix SDK:

   ```bash
   curl -L \
     https://raw.githubusercontent.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit/main/glyph-matrix-sdk-2.0.aar \
     -o app/libs/glyph-matrix-sdk-2.0.aar
   ```

4. Build and verify the project:

   ```bash
   ./gradlew testDebugUnitTest lintDebug assembleDebug
   ```

5. Test hardware-facing changes on a real Nothing Phone (4a) Pro. There is no emulator for the physical Glyph Matrix.

## Making changes

```bash
git checkout -b fix/short-description
```

- Follow existing Kotlin and Jetpack Compose conventions.
- Prefer the smallest implementation that solves the current problem.
- Preserve accessibility labels, touch-target sizes, safe areas, and reduced-motion behavior.
- Add or update a focused unit test for non-trivial rendering or state logic.
- Keep every 13 × 13 frame legible on physical hardware, not only in the app preview.

## Pull requests

Include:

- What changed and why
- Screenshots for companion-app UI changes
- A short video or frame sequence for Glyph Matrix animation changes when possible
- The Nothing OS build used for hardware testing
- Confirmation that tests, lint, and assembly pass

By contributing, you agree that your contribution is licensed under the repository's MIT License. The separate Nothing Glyph Matrix SDK terms still apply to SDK usage.
