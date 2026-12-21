package com.j5play.m3u.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.j5play.m3u.cast.PassengerCastState
import com.j5play.m3u.cast.QrCodeRenderer
import com.j5play.m3u.ui.theme.EvAmber
import com.j5play.m3u.ui.theme.EvBorderSubtle
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvEmerald
import com.j5play.m3u.ui.theme.EvRose
import com.j5play.m3u.ui.theme.EvSurfaceElevated
import com.j5play.m3u.ui.theme.EvTextPrimary
import com.j5play.m3u.ui.theme.EvTextSecondary

/**
 * High-contrast QR Code modal for Passenger Cast (Wi-Fi / Hotspot local web remote).
 * Designed to scan cleanly in <1s on iPhone and Android cameras inside a dim EV cabin.
 */
@Composable
fun PassengerCastDialog(
    state: PassengerCastState,
    onStart: () -> Unit,
    onRefreshNetwork: () -> Unit,
    onSelectIp: (String) -> Unit,
    onRegeneratePin: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (!state.isRunning) {
            onStart()
        } else {
            onRefreshNetwork()
        }
    }

    val qrUrl = state.qrUrl
    val qrBitmap = remember(qrUrl) {
        qrUrl?.let { QrCodeRenderer.renderBitmap(it, targetPixels = 512) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = if (state.isRunning) EvEmerald else EvCyan
                )
                Column {
                    Text(
                        text = "รีโมทผู้โดยสาร (QR Code)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (state.isRunning) "เปิดรับการเชื่อมต่อในวง Wi-Fi / Hotspot" else "กำลังเตรียมเซิร์ฟเวอร์...",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.isRunning) EvEmerald else EvTextSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (qrBitmap != null && state.baseUrl != null) {
                    // Crisp white quiet-zone card for fast scanning in dark car cabins
                    Box(
                        modifier = Modifier
                            .size(216.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .border(1.dp, EvBorderSubtle, RoundedCornerShape(18.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Code รีโมทผู้โดยสาร",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.size(196.dp)
                        )
                    }

                    Surface(
                        color = EvSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, EvBorderSubtle, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = state.baseUrl.orEmpty(),
                                style = MaterialTheme.typography.titleSmall,
                                color = EvCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = EvAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "รหัส PIN: ${state.pin}  (สแกน QR เข้าอัตโนมัติ)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EvAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (state.availableIps.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("เลือก IP:", style = MaterialTheme.typography.labelSmall, color = EvTextSecondary)
                            state.availableIps.forEach { ip ->
                                FilterChip(
                                    selected = ip == state.activeIp,
                                    onClick = { onSelectIp(ip) },
                                    label = { Text(ip) }
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = EvSurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = EvAmber,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = state.errorMessage
                                    ?: "กำลังค้นหาวง Wi-Fi / Hotspot ของเครื่อง...",
                                style = MaterialTheme.typography.bodySmall,
                                color = EvTextPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (!state.lastClientAction.isNullOrBlank()) {
                    Text(
                        text = "คำสั่งล่าสุดจากผู้โดยสาร (${state.actionCount}): ${state.lastClientAction}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EvEmerald,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = "วิธีใช้: เชื่อมมือถือผู้โดยสาร (iPhone / Android) เข้า Hotspot หรือ Wi-Fi เดียวกัน แล้วสแกน QR เพื่อส่ง YouTube, ลิงก์หนัง, คาราโอเกะ หรือเปลี่ยนช่อง M3U ขึ้นจอรถได้ทันที (ไม่ต้องลงแอป)",
                    style = MaterialTheme.typography.labelSmall,
                    color = EvTextSecondary,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRefreshNetwork,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("รีเฟรช IP")
                    }
                    if (state.isRunning) {
                        OutlinedButton(
                            onClick = onRegeneratePin,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("สุ่ม PIN ใหม่")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(if (state.isRunning) "ซ่อน (เปิดต่อในพื้นหลัง)" else "ปิด")
            }
        },
        dismissButton = {
            if (state.isRunning) {
                TextButton(
                    onClick = {
                        onStop()
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = EvRose)
                ) {
                    Text("ปิดรีโมทผู้โดยสาร")
                }
            }
        }
    )
}
