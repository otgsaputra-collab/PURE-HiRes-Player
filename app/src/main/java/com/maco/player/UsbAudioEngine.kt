package com.maco.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

data class UsbAudioState(
    val usbConnected: Boolean = false,
    val deviceName: String? = null,
    val bitPerfectAvailable: Boolean = false,
    val preferredApplied: Boolean = false,
    val supportedFormats: String = "",
    val detail: String = "Waiting for USB audio device"
)

/**
 * USB mixer capability and preferred-attribute controller.
 *
 * Important: preferred mixer attributes configure the output policy for matching
 * USAGE_MEDIA playback from this app UID. This alone does not prove that an
 * actual player stream is currently active or bit-perfect.
 */
class UsbAudioEngine(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _state = MutableStateFlow(UsbAudioState())
    val state: StateFlow<UsbAudioState> = _state
    private var selectedDevice: AudioDeviceInfo? = null
    private var bitPerfectProfile: AudioMixerAttributes? = null

    private val mediaAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    suspend fun refresh() = withContext(Dispatchers.IO) {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        if (outputs.isEmpty()) {
            selectedDevice = null
            bitPerfectProfile = null
            _state.value = UsbAudioState(
                detail = if (Build.VERSION.SDK_INT >= 34)
                    "No USB audio output detected"
                else "Preferred mixer APIs require Android 14+"
            )
            return@withContext
        }

        val device = outputs.first()
        selectedDevice = device
        val name = device.productName?.toString() ?: "USB Audio Device"

        if (Build.VERSION.SDK_INT < 34) {
            bitPerfectProfile = null
            _state.value = UsbAudioState(
                usbConnected = true,
                deviceName = name,
                detail = "DAC detected. Android 14+ is required for preferred-mixer control."
            )
            return@withContext
        }

        val supported = runCatching {
            audioManager.getSupportedMixerAttributes(device)
        }.getOrElse { emptyList() }

        bitPerfectProfile = supported.firstOrNull {
            it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT
        }

        val formats = supported.map { attr ->
            val format = attr.format
            val behavior = if (attr.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT)
                "BIT_PERFECT" else "DEFAULT"
            "${format.sampleRate} Hz • encoding ${format.encoding} • $behavior"
        }.distinct().joinToString(separator = "\n")

        val current = runCatching {
            audioManager.getPreferredMixerAttributes(mediaAttributes, device)
        }.getOrNull()

        _state.value = UsbAudioState(
            usbConnected = true,
            deviceName = name,
            bitPerfectAvailable = bitPerfectProfile != null,
            preferredApplied = current?.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT,
            supportedFormats = formats,
            detail = when {
                bitPerfectProfile != null -> "DAC and Android advertise a BIT_PERFECT mixer profile. Apply it before playback."
                else -> "DAC detected, but this Android audio HAL did not advertise BIT_PERFECT."
            }
        )
    }

    suspend fun enableBitPerfect(): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < 34) {
            _state.value = _state.value.copy(detail = "BIT_PERFECT mixer control requires Android 14+.")
            return@withContext false
        }
        val device = selectedDevice
        val profile = bitPerfectProfile
        if (device == null || profile == null) {
            _state.value = _state.value.copy(detail = "No compatible BIT_PERFECT profile is available for this USB DAC.")
            return@withContext false
        }

        val accepted = runCatching {
            audioManager.setPreferredMixerAttributes(mediaAttributes, device, profile)
        }.getOrElse { false }

        val active = runCatching {
            audioManager.getPreferredMixerAttributes(mediaAttributes, device)
        }.getOrNull()

        val verified = accepted &&
            active?.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT &&
            active.format == profile.format

        _state.value = _state.value.copy(
            preferredApplied = verified,
            detail = if (verified)
                "Android accepted and reports the BIT_PERFECT preference. Actual stream verification is still pending."
            else
                "Android did not confirm the requested BIT_PERFECT preference."
        )
        verified
    }

    suspend fun disableBitPerfect(): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < 34) return@withContext false
        val device = selectedDevice ?: return@withContext false
        val cleared = runCatching {
            audioManager.clearPreferredMixerAttributes(mediaAttributes, device)
        }.getOrElse { false }
        _state.value = _state.value.copy(
            preferredApplied = false,
            detail = if (cleared) "Preferred mixer attributes cleared." else "Could not clear preferred mixer attributes."
        )
        cleared
    }
}
