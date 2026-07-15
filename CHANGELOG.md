# Changelog

All notable ClipMatrix changes are documented here.

## Unreleased

## [1.4.0] - 2026-07-16

### Added

- Face-focused settings with live Glyph Matrix previews
- Bars, wave, and beat music visualizer styles
- Ring, glow, liquid, battery, and bolt charging styles
- Configurable low-battery Glyph alerts
- Number and fill notification styles with `99+` count support
- Curious, sleepy, happy, and dancing puppy moods
- Smart puppy reactions for charging, cleared alert overload, and music ending
- Gentle night mode with sleepy animation and automatic brightness reduction
- In-app mood preview and separate smart-reaction and night-mode controls
- Sensor-aware pickup greetings, tilt-following eyes, pocket suppression, and dark-room behavior

### Changed

- Puppy reactions now wait for higher-priority faces to finish instead of being discarded
- Blocked puppy appearances retry promptly rather than restarting the full random wait
- Puppy appearance deadlines now survive Nothing OS unbinding and rebinding the Toy service
- A quick first greeting appears when no saved puppy schedule exists
- Puppy animation timing now gives dancing and sleepy moods distinct rhythms

## [1.3.1] - 2026-07-14

### Added

- Open-source contribution, conduct, security, issue, pull-request, and CI files
- Expanded README with application screenshots and complete setup instructions

### Fixed

- Puppy low-battery description now renders a single percent sign

### Changed

- Nothing's proprietary Glyph Matrix SDK AAR is downloaded separately and is no longer tracked

## [1.3.0] - 2026-07-14

### Added

- Custom launcher icon and monochrome themed icon
- Animated playful, concerned, and angry puppy moods
- Separate puppy minimum and maximum appearance intervals
- Puppy duration and brightness controls
- Call, notification-overload, and low-battery reactions
- Nothing Phone (4a) Pro compatibility gate
- Clock, charging, notification, and live music faces
