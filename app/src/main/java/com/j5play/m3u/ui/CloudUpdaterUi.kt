package com.j5play.m3u.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.j5play.m3u.BuildConfig
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvEmerald
import com.j5play.m3u.ui.theme.EvSurface
import com.j5play.m3u.ui.theme.EvTextSecondary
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
    when (updateState) {
        is UpdateUiState.UpdateAvailable -> {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E3346)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = EvCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "มีอัปเดตใหม่ ${updateState.info.tagName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = EvCyan,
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
                    Button(onClick = { onOpenDetails(updateState.info) }) {
                        Text("อัปเดตเลย")
                    }
                }
            }
        }

        is UpdateUiState.Downloading -> {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E3346)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "กำลังดาวน์โหลดอัปเดต ${updateState.info.tagName} (${updateState.progressPercent}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = EvCyan
                    )
                    LinearProgressIndicator(
                        progress = { updateState.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = EvCyan
                    )
                }
            }
        }

        is UpdateUiState.ReadyToInstall -> {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10382C)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ดาวน์โหลด ${updateState.info.tagName} เสร็จแล้ว",
                            style = MaterialTheme.typography.titleSmall,
                            color = EvEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "แตะเพื่อติดตั้งอัปเดตทับเวอร์ชันเดิม",
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary
                        )
                    }
                    Button(onClick = { onInstallReady(updateState.apkFile) }) {
                        Text("ติดตั้ง")
                    }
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
        title = { Text("อัปเดตเวอร์ชันใหม่ ${info.tagName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "เวอร์ชันปัจจุบัน: v${BuildConfig.VERSION_NAME} → ใหม่: ${info.tagName}" +
                        if (sizeLabel.isNotBlank()) " ($sizeLabel)" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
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
                        text = "หมายเหตุ: Release นี้ยังไม่มีไฟล์ .apk แนบ กรุณาตรวจสอบหน้า GitHub Releases",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownload,
                enabled = info.apkDownloadUrl != null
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
    Card(
        colors = CardDefaults.cardColors(containerColor = EvSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = EvCyan
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "อัปเดตแอปจาก Cloud (GitHub Releases)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "เวอร์ชันปัจจุบัน: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • ${AppUpdateManager.GITHUB_OWNER}/${AppUpdateManager.GITHUB_REPO}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvTextSecondary
                    )
                }
            }

            when (updateState) {
                UpdateUiState.Checking -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = EvCyan)
                    Text("กำลังตรวจสอบเวอร์ชันล่าสุดบน GitHub...", style = MaterialTheme.typography.bodySmall, color = EvCyan)
                }

                is UpdateUiState.UpToDate -> {
                    Text(
                        text = "แอปเป็นเวอร์ชันล่าสุดแล้ว (v${updateState.checkedVersion})",
                        style = MaterialTheme.typography.bodySmall,
                        color = EvEmerald
                    )
                }

                is UpdateUiState.UpdateAvailable -> {
                    val sizeText = AppUpdateManager.formatSizeMb(updateState.info.apkSizeBytes)
                    Text(
                        text = "พบเวอร์ชันใหม่: ${updateState.info.tagName}" +
                            if (sizeText.isNotBlank()) " ($sizeText)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EvCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (updateState.info.releaseNotes.isNotBlank()) {
                        Text(
                            text = updateState.info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary
                        )
                    }
                    Button(
                        onClick = { onDownloadUpdate(updateState.info) },
                        enabled = updateState.info.apkDownloadUrl != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ดาวน์โหลดและติดตั้ง ${updateState.info.tagName}")
                    }
                }

                is UpdateUiState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { updateState.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ติดตั้งอัปเดต ${updateState.info.tagName}")
                    }
                }

                is UpdateUiState.Error -> {
                    Text(
                        text = updateState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                UpdateUiState.Idle -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCheckUpdate,
                    enabled = updateState !is UpdateUiState.Checking && updateState !is UpdateUiState.Downloading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ตรวจอัปเดตตอนนี้")
                }
                OutlinedButton(
                    onClick = { onOpenReleasesPage("${AppUpdateManager.REPO_HTML_URL}/releases") }
                ) {
                    Text("หน้า Releases")
                }
            }
        }
    }
}
