package com.j5play.m3u.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.j5play.m3u.BuildConfig
import com.j5play.m3u.ui.components.IconWell
import com.j5play.m3u.ui.theme.EvBorderHighlight
import com.j5play.m3u.ui.theme.EvBorderSubtle
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvEmerald
import com.j5play.m3u.ui.theme.EvIndigo
import com.j5play.m3u.ui.theme.EvRose
import com.j5play.m3u.ui.theme.EvTextPrimary
import com.j5play.m3u.ui.theme.EvTextSecondary
import com.j5play.m3u.ui.theme.LocalJ5Palette
import com.j5play.m3u.updater.AppUpdateManager
import com.j5play.m3u.updater.ReleaseUpdateInfo
import com.j5play.m3u.updater.UpdateUiState
import java.io.File

@Composable
fun CloudUpdateBanner(
    updateState: UpdateUiState,
    onOpenDetails: (ReleaseUpdateInfo) -> Unit,
    onInstallReady: (File) -> Unit
) {
    val palette = LocalJ5Palette.current
    when (updateState) {
        is UpdateUiState.UpdateAvailable -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (palette.isLight) {
                            Brush.horizontalGradient(listOf(Color(0xFFEFF6FF), Color(0xFFFFFFFF)))
                        } else {
                            Brush.horizontalGradient(listOf(Color(0xFF0E2942), Color(0xFF1A2246)))
                        }
                    )
                    .border(1.dp, EvBorderHighlight, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconWell(
                        icon = Icons.Rounded.AutoAwesome,
                        tint = EvCyan,
                        size = 38.dp,
                        iconSize = 20.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "พร้อมอัปเดต ${updateState.info.tagName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = EvTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = updateState.info.releaseTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onOpenDetails(updateState.info) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("อัปเดต")
                    }
                }
            }
        }

        is UpdateUiState.Downloading -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (palette.isLight) Color(0xFFFFFFFF) else Color(0xFF0E2238))
                    .border(1.dp, EvBorderHighlight, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "กำลังดาวน์โหลด ${updateState.info.tagName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = EvTextPrimary
                    )
                    Text(
                        text = "${updateState.progressPercent}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = EvCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { updateState.progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = EvCyan
                )
            }
        }

        is UpdateUiState.ReadyToInstall -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (palette.isLight) palette.emeraldSoft else Color(0xFF0D2B22))
                    .border(1.dp, EvEmerald.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconWell(icon = Icons.Rounded.CheckCircle, tint = EvEmerald)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ดาวน์โหลด ${updateState.info.tagName} เสร็จแล้ว",
                        style = MaterialTheme.typography.titleSmall,
                        color = EvTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "แตะเพื่อติดตั้งอัปเดตทันที",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                }
                Button(
                    onClick = { onInstallReady(updateState.apkFile) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EvEmerald)
                ) {
                    Text("ติดตั้ง", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        else -> Unit
    }
}

@Composable
fun CloudUpdateDialog(
    info: ReleaseUpdateInfo,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val sizeLabel = AppUpdateManager.formatSizeMb(info.apkSizeBytes)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconWell(icon = Icons.Rounded.CloudDownload, tint = EvCyan, size = 34.dp, iconSize = 18.dp)
                Spacer(Modifier.width(10.dp))
                Text("อัปเดตเป็น ${info.tagName}")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME} → ${info.tagName}" +
                        if (sizeLabel.isNotBlank()) " • $sizeLabel" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = EvCyan
                )
                if (info.releaseNotes.isNotBlank()) {
                    Text(
                        text = info.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                }
                if (info.apkDownloadUrl == null) {
                    Text(
                        text = "Release นี้ยังไม่มีไฟล์ .apk แนบ กรุณาตรวจสอบหน้า GitHub Releases",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvRose
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownload,
                enabled = info.apkDownloadUrl != null,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("ดาวน์โหลดและติดตั้ง")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ไว้ทีหลัง") }
        }
    )
}

@Composable
fun CloudUpdaterCard(
    updateState: UpdateUiState,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: (ReleaseUpdateInfo) -> Unit,
    onInstallReady: (File) -> Unit,
    onOpenReleasesPage: (String) -> Unit
) {
    val palette = LocalJ5Palette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (palette.isLight) {
                    Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F6FE)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFF102542), Color(0xFF161D38), Color(0xFF0E1626)))
                }
            )
            .border(1.dp, if (palette.isLight) palette.borderSubtle else EvBorderHighlight, RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(EvCyan, EvIndigo))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "J5PlayM3U • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleMedium,
                    color = EvTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Build ${BuildConfig.VERSION_CODE} • อัปเดตผ่าน Cloud อัตโนมัติ",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary
                )
            }
        }

        when (updateState) {
            UpdateUiState.Checking -> {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = EvCyan
                )
                Text(
                    text = "กำลังเช็กเวอร์ชันล่าสุดบน GitHub...",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvCyan
                )
            }

            is UpdateUiState.UpToDate -> {
                Text(
                    text = "เป็นเวอร์ชันล่าสุดแล้ว (v${updateState.checkedVersion})",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvEmerald,
                    fontWeight = FontWeight.Medium
                )
            }

            is UpdateUiState.UpdateAvailable -> {
                val sizeText = AppUpdateManager.formatSizeMb(updateState.info.apkSizeBytes)
                Text(
                    text = "พบเวอร์ชันใหม่ ${updateState.info.tagName}" +
                        if (sizeText.isNotBlank()) " ($sizeText)" else "",
                    style = MaterialTheme.typography.titleSmall,
                    color = EvCyan
                )
                Button(
                    onClick = { onDownloadUpdate(updateState.info) },
                    enabled = updateState.info.apkDownloadUrl != null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("ดาวน์โหลดและติดตั้ง ${updateState.info.tagName}")
                }
            }

            is UpdateUiState.Downloading -> {
                LinearProgressIndicator(
                    progress = { updateState.progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = EvCyan
                )
                Text(
                    text = "กำลังดาวน์โหลด APK: ${updateState.progressPercent}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvCyan
                )
            }

            is UpdateUiState.ReadyToInstall -> {
                Button(
                    onClick = { onInstallReady(updateState.apkFile) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EvEmerald)
                ) {
                    Text("ติดตั้งอัปเดต ${updateState.info.tagName}", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            is UpdateUiState.Error -> {
                Text(
                    text = updateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = EvRose
                )
            }

            UpdateUiState.Idle -> Unit
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onCheckUpdate,
                enabled = updateState !is UpdateUiState.Checking && updateState !is UpdateUiState.Downloading,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("ตรวจอัปเดต")
            }
            OutlinedButton(
                onClick = { onOpenReleasesPage("${AppUpdateManager.REPO_HTML_URL}/releases") },
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, EvBorderSubtle)
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Releases")
            }
        }
    }
}
