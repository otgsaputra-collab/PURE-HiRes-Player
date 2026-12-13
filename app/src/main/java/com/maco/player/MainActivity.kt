package com.maco.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var usbAudio: UsbAudioEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbAudio = UsbAudioEngine(this)
        setContent {
            val state by usbAudio.state.collectAsState()
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF090B0E)) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("MACO", color = Color.White, fontSize = 30.sp)
                                Text("PURE AUDIO EXPERIENCE", color = Color(0xFF8E9AA8), fontSize = 10.sp, letterSpacing = 2.sp)
                            }
                            Text("0.1.1", color = Color(0xFF8E9AA8), fontSize = 12.sp)
                        }
                        Text("AUDIO OUTPUT", color = Color(0xFF8E9AA8), fontSize = 11.sp, letterSpacing = 2.sp)
                        Surface(Modifier.fillMaxWidth(), color = Color(0xFF151A20), shape = RoundedCornerShape(20.dp)) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (state.usbConnected) "USB DAC CONNECTED" else "USB DAC NOT CONNECTED",
                                    color = if (state.usbConnected) Color(0xFF7DD9B0) else Color(0xFFE0B878), fontSize = 12.sp)
                                Text(state.deviceName ?: "Connect a USB DAC to begin", color = Color.White, fontSize = 19.sp)
                                Text(state.detail, color = Color(0xFF9AA5B1), fontSize = 12.sp)
                            }
                        }
                        Text("EXCLUSIVE OUTPUT", color = Color(0xFF8E9AA8), fontSize = 11.sp, letterSpacing = 2.sp)
                        Surface(Modifier.fillMaxWidth(), color = Color(0xFF151A20), shape = RoundedCornerShape(20.dp)) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (state.preferredApplied) "BIT-PERFECT PREFERENCE ACTIVE"
                                    else if (state.bitPerfectAvailable) "BIT-PERFECT PROFILE AVAILABLE"
                                    else "BIT-PERFECT NOT ADVERTISED",
                                    color = if (state.preferredApplied) Color(0xFF7DD9B0) else Color(0xFFE0B878), fontSize = 12.sp)
                                Text(state.supportedFormats.ifEmpty { "No supported mixer profiles reported" },
                                    color = Color.White, fontSize = 13.sp)
                                Button(
                                    onClick = { lifecycleScope.launch { usbAudio.enableBitPerfect() } },
                                    enabled = state.usbConnected && state.bitPerfectAvailable && !state.preferredApplied,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB8DCCB), contentColor = Color(0xFF101713))
                                ) { Text("Enable BIT-PERFECT") }
                                Button(
                                    onClick = { lifecycleScope.launch { usbAudio.disableBitPerfect() } },
                                    enabled = state.preferredApplied,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303944), contentColor = Color.White)
                                ) { Text("Return to Android mixer") }
                                Text("Preference confirmation is not proof of an active bit-perfect stream. Playback-stream verification comes next.",
                                    color = Color(0xFF9AA5B1), fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("USB AUDIO ENGINE • STREAM PLAYER NEXT", color = Color(0xFF64707C), fontSize = 10.sp, letterSpacing = 1.sp)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::usbAudio.isInitialized) lifecycleScope.launch { usbAudio.refresh() }
    }
}
