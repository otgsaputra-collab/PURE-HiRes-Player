package com.maco.player

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

data class UsbAudioState(val usbConnected: Boolean = false, val deviceName: String? = null, val bitPerfectAvailable: Boolean = false, val supportedFormats: String = "", val detail: String = "Waiting for USB audio device")

/** Capability probe only: a detected DAC is not proof of an active bit-perfect stream. */
class UsbAudioEngine(context: Context) {
 private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
 private val _state = MutableStateFlow(UsbAudioState())
 val state: StateFlow<UsbAudioState> = _state

 suspend fun refresh() = withContext(Dispatchers.IO) {
  val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter { it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
  if (outputs.isEmpty()) {
   _state.value = UsbAudioState(detail = if (Build.VERSION.SDK_INT >= 34) "No USB audio output detected" else "Preferred USB mixer query requires Android 14+")
   return@withContext
  }
  val device = outputs.first()
  val name = device.productName?.toString() ?: "USB Audio Device"
  if (Build.VERSION.SDK_INT < 34) {
   _state.value = UsbAudioState(usbConnected = true, deviceName = name, detail = "DAC detected. Android 14+ is required for preferred-mixer APIs.")
   return@withContext
  }
  val supported = runCatching { audioManager.getSupportedMixerAttributes(device) }.getOrElse { emptyList() }
  val bitPerfect = supported.any { it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }
  val formats = supported.map { attr ->
   val f = attr.format
   f.sampleRate.toString() + " Hz • encoding " + f.encoding + " • " + if (attr.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT) "BIT_PERFECT" else "DEFAULT"
  }.distinct().joinToString(separator = "\n")
  _state.value = UsbAudioState(usbConnected = true, deviceName = name, bitPerfectAvailable = bitPerfect, supportedFormats = formats, detail = if (bitPerfect) "Android reports a bit-perfect mixer profile." else "DAC detected, but Android did not report a bit-perfect mixer profile.")
 }
}
