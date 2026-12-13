# MACO — Pure Audio Experience

MACO evolves the PURE Hi-Res Player Android repository. Milestone 0.1.0 establishes a native Kotlin/Compose Android app and a USB audio capability probe.

## Current foundation
- Native Android app scaffold.
- USB audio output discovery through Android AudioManager.
- Android 14+ preferred-mixer capability query.
- Reports BIT_PERFECT availability only when the connected USB output advertises that mixer behavior.
- Does not claim an active bit-perfect stream based on device detection alone.

## Audio roadmap
1. Discover USB outputs and supported mixer attributes.
2. Match source sample rate, channel layout and encoding to a supported mixer profile.
3. Request BIT_PERFECT behavior for the playback stream.
4. Verify the accepted output configuration and expose real playback status.
5. Keep EQ, DSP, ReplayGain and software volume out of the bit-perfect path.

Android BIT_PERFECT mixer behavior is optional and depends on the device Audio HAL. USB DAC detection alone does not guarantee support.

## TIDAL
TIDAL playback will use the official, unmodified TIDAL Android Player SDK. TIDAL documents this Player module as the only allowed way for third-party applications to incorporate TIDAL playback. App registration and credentials are required.

## Build
Open in Android Studio with JDK 17 and Android SDK 35, sync Gradle, then build the app configuration.

## References
- https://source.android.com/docs/core/audio/preferred-mixer-attr
- https://developer.android.com/reference/android/media/AudioMixerAttributes
- https://tidal-music.github.io/tidal-sdk-android/player/
- https://developer.tidal.com/
