# MACO — Pure Audio Experience

MACO evolves the existing PURE Hi-Res Player repository. The first milestone prioritizes USB DAC output and Android's preferred mixer APIs.

## Reference test setup
- Phone: POCO X6 Pro 5G (HyperOS; exact Android/build version to be recorded during device testing).
- USB DAC: TRN Black Pearl (manufacturer specifications: PCM up to 32-bit/384 kHz and DSD256).

## Current foundation
- Native Kotlin / Jetpack Compose Android application scaffold.
- USB audio output discovery through Android AudioManager.
- Android 14+ preferred-mixer capability query.
- Request and clear a supported BIT_PERFECT preferred mixer profile for USAGE_MEDIA.
- Read back the preferred mixer attributes and only report preference confirmation when Android returns the expected behavior and format.
- Does not claim that an active stream is bit-perfect: a playback engine must use matching AudioAttributes and AudioFormat, and the actual route/output must still be tested.

## Important technical constraints
Android's USB preferred-mixer APIs are available from Android 14 (API 34). DEFAULT mixer attributes are supported by the platform path, but BIT_PERFECT is optional and depends on the device's Audio HAL. A detected USB DAC or a successful preference request alone is not proof of bit-perfect audio. In BIT_PERFECT mode, software volume scaling, resampling, DSP effects and mixing must not alter the stream.

## Next audio milestones
1. Build a local-file playback engine using a stable audio output backend.
2. Use the same USAGE_MEDIA AudioAttributes and exact matching AudioFormat as the selected preferred mixer profile.
3. Route playback to the selected USB DAC and observe playback routing/configuration.
4. Add source-to-DAC format matching, sample-rate switching, gapless playback and stream diagnostics.
5. Test PCM at several source rates on POCO X6 Pro + TRN Black Pearl. Validate DSD separately; do not label DSD as native unless the playback backend and device route actually support it.
6. Integrate TIDAL only through its official Android Player SDK and its licensing/registration requirements.

## Build
Open in Android Studio with JDK 17 and Android SDK 35, sync Gradle, then build the app configuration. Build and hardware validation have not yet been completed.

## References
- Android preferred mixer attributes: https://source.android.com/docs/core/audio/preferred-mixer-attr
- Android AudioManager: https://developer.android.com/reference/android/media/AudioManager
- Android AudioMixerAttributes: https://developer.android.com/reference/android/media/AudioMixerAttributes
- TRN Black Pearl: https://trn-audio.com/trn-black-pearl.html
- TIDAL Developer Platform: https://developer.tidal.com/
