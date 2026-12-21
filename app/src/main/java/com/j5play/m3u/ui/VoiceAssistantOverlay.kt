package com.j5play.m3u.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.j5play.m3u.ui.theme.EvAmber
import com.j5play.m3u.ui.theme.EvBorderHighlight
import com.j5play.m3u.ui.theme.EvBorderSubtle
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvIndigo
import com.j5play.m3u.ui.theme.EvRose
import com.j5play.m3u.ui.theme.EvSurface
import com.j5play.m3u.ui.theme.EvTextPrimary
import com.j5play.m3u.ui.theme.EvTextSecondary
import com.j5play.m3u.ui.theme.LocalJ5Palette

private val quickSampleVoiceCommands = listOf(
    "เปิด YouTube",
    "เปิด Viu",
    "เปิด iQIYI",
    "หาสถานีชาร์จ",
    "แบ่ง 2 จอ",
    "ลดแสงกลางคืน",
    "ตั้งเวลาปิด 30 นาที",
    "เปิดคลังวิดีโอ"
)

@Stable
class VoiceAssistantController(
    private val context: Context,
    private val onRequestAudioPermission: ((Boolean) -> Unit) -> Unit,
    private val onLaunchSystemVoiceFallback: ((List<String>) -> Unit) -> Unit,
    private val onHypothesesReady: (List<String>) -> Unit
) {
    var isOverlayVisible by mutableStateOf(false)
        private set
    var isListening by mutableStateOf(false)
        private set
    var partialText by mutableStateOf("")
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var rmsLevel by mutableFloatStateOf(0f)
        private set

    private var recognizer: SpeechRecognizer? = null

    fun startVoiceCommand() {
        onRequestAudioPermission { granted ->
            if (!granted) {
                isOverlayVisible = true
                isListening = false
                errorMessage = "กรุณาอนุญาตสิทธิ์ไมโครโฟน เพื่อสั่งงานด้วยเสียง"
                return@onRequestAudioPermission
            }
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                startInlineRecognizer()
            } else {
                isOverlayVisible = false
                isListening = false
                onLaunchSystemVoiceFallback { matches ->
                    if (matches.isNotEmpty()) {
                        onHypothesesReady(matches)
                    }
                }
            }
        }
    }

    fun submitSampleCommand(command: String) {
        dismiss()
        onHypothesesReady(listOf(command))
    }

    fun stopListening() {
        isListening = false
        rmsLevel = 0f
        runCatching { recognizer?.stopListening() }
    }

    fun dismiss() {
        isOverlayVisible = false
        isListening = false
        partialText = ""
        errorMessage = null
        rmsLevel = 0f
        releaseRecognizer()
    }

    fun releaseRecognizer() {
        runCatching {
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
    }

    private fun startInlineRecognizer() {
        releaseRecognizer()
        isOverlayVisible = true
        isListening = true
        partialText = ""
        errorMessage = null
        rmsLevel = 0f

        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (sr == null) {
            isOverlayVisible = false
            isListening = false
            onLaunchSystemVoiceFallback { matches ->
                if (matches.isNotEmpty()) onHypothesesReady(matches)
            }
            return
        }

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                errorMessage = null
            }

            override fun onBeginningOfSpeech() {
                isListening = true
            }

            override fun onRmsChanged(rmsdB: Float) {
                rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                isListening = false
                rmsLevel = 0f
            }

            override fun onError(error: Int) {
                isListening = false
                rmsLevel = 0f
                if (error == SpeechRecognizer.ERROR_CLIENT) return
                errorMessage = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "ไม่ได้ยินคำสั่งเสียง ลองแตะไมค์แล้วพูดอีกครั้งครับ"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "เชื่อมต่ออินเทอร์เน็ตสำหรับแปลเสียงไม่สำเร็จ"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "ยังไม่ได้รับอนุญาตสิทธิ์ไมโครโฟน"
                    SpeechRecognizer.ERROR_AUDIO -> "ไม่สามารถใช้งานไมโครโฟนได้ในขณะนี้"
                    else -> "รับเสียงไม่สำเร็จ (รหัส $error) ลองพูดใหม่อีกครั้ง"
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                rmsLevel = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                if (matches.isNotEmpty()) {
                    dismiss()
                    onHypothesesReady(matches)
                } else {
                    errorMessage = "ไม่สามารถจับใจความได้ ลองพูดใหม่อีกครั้งครับ"
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!partial.isNullOrBlank()) {
                    partialText = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        recognizer = sr
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "th-TH")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "th-TH")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        val started = runCatching { sr.startListening(intent) }.isSuccess
        if (!started) {
            isOverlayVisible = false
            isListening = false
            releaseRecognizer()
            onLaunchSystemVoiceFallback { matches ->
                if (matches.isNotEmpty()) onHypothesesReady(matches)
            }
        }
    }
}

@Composable
fun rememberVoiceAssistantController(
    onRequestAudioPermission: ((Boolean) -> Unit) -> Unit,
    onLaunchSystemVoiceFallback: ((List<String>) -> Unit) -> Unit,
    onHypothesesReady: (List<String>) -> Unit
): VoiceAssistantController {
    val context = LocalContext.current
    val latestReqPerm by rememberUpdatedState(onRequestAudioPermission)
    val latestFallback by rememberUpdatedState(onLaunchSystemVoiceFallback)
    val latestReady by rememberUpdatedState(onHypothesesReady)

    val controller = remember(context) {
        VoiceAssistantController(
            context = context,
            onRequestAudioPermission = { cb -> latestReqPerm(cb) },
            onLaunchSystemVoiceFallback = { cb -> latestFallback(cb) },
            onHypothesesReady = { list -> latestReady(list) }
        )
    }

    DisposableEffect(controller) {
        onDispose {
            controller.releaseRecognizer()
        }
    }

    return controller
}

/**
 * High-contrast, touch-friendly Obsidian Glass voice listening overlay rendered directly inside
 * CarTheaterScreen or J5AppScreen so Android Auto stays in-app without window focus switches.
 */
@Composable
fun VoiceAssistantOverlay(
    controller: VoiceAssistantController,
    modifier: Modifier = Modifier
) {
    if (!controller.isOverlayVisible) return

    val pulseScale by animateFloatAsState(
        targetValue = if (controller.isListening) 1f + (controller.rmsLevel * 0.28f) else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "voicePulse"
    )

    val palette = LocalJ5Palette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.overlayScrim)
            .clickable { controller.dismiss() }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    if (palette.isLight) {
                        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF4F7FB)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFF13223A), EvSurface))
                    }
                )
                .border(1.dp, if (palette.isLight) palette.borderSubtle else EvBorderHighlight, RoundedCornerShape(26.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "สั่งงานด้วยเสียง (ไทย / อังกฤษ)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EvTextPrimary
                )
                IconButton(
                    onClick = { controller.dismiss() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "ปิด",
                        tint = EvTextSecondary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center
            ) {
                if (controller.isListening) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(EvCyan.copy(alpha = 0.22f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(
                            if (controller.isListening) {
                                Brush.linearGradient(listOf(EvCyan, EvIndigo))
                            } else if (palette.isLight) {
                                Brush.linearGradient(listOf(palette.surfaceHigh, palette.borderSubtle))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFF28354B), Color(0xFF1D283B)))
                            }
                        )
                        .clickable {
                            if (controller.isListening) {
                                controller.stopListening()
                            } else {
                                controller.startVoiceCommand()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (controller.isListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = "ไมโครโฟน",
                        tint = if (controller.isListening) Color.White else EvAmber,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            val statusText = when {
                controller.partialText.isNotBlank() -> "\"${controller.partialText}\""
                controller.isListening -> "กำลังฟัง... พูดได้เลย เช่น \"เปิด YouTube\""
                !controller.errorMessage.isNullOrBlank() -> controller.errorMessage.orEmpty()
                else -> "แตะไอคอนไมค์เพื่อเริ่มพูดคำสั่ง"
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.titleSmall,
                color = when {
                    controller.partialText.isNotBlank() -> EvCyan
                    !controller.errorMessage.isNullOrBlank() -> EvRose
                    else -> EvTextPrimary
                },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "ตัวอย่างคำสั่ง (แตะใช้งานได้ทันที):",
                style = MaterialTheme.typography.labelSmall,
                color = EvTextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickSampleVoiceCommands.forEach { sample ->
                    FilterChip(
                        selected = false,
                        onClick = { controller.submitSampleCommand(sample) },
                        label = { Text(sample) }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { controller.dismiss() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EvBorderSubtle)
                ) {
                    Text("ยกเลิก")
                }
                Button(
                    onClick = { controller.startVoiceCommand() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (controller.isListening) "ฟังใหม่" else "พูดอีกครั้ง")
                }
            }
        }
    }
}
