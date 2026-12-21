package com.j5play.m3u.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.j5play.m3u.data.CinemaTimeFormat
import com.j5play.m3u.ev.EvAnalyticsEngine
import com.j5play.m3u.ev.EvChargeRecord
import com.j5play.m3u.ev.EvDailyDistancePoint
import com.j5play.m3u.ev.EvDashboardSummary
import com.j5play.m3u.ev.EvSpeedBandEfficiency
import com.j5play.m3u.ev.EvTripRecord
import com.j5play.m3u.ev.EvVehicleProfile
import com.j5play.m3u.ev.LiveEvTripState
import com.j5play.m3u.ui.components.GlassCard
import com.j5play.m3u.ui.components.IconWell
import com.j5play.m3u.ui.components.SectionHeader
import com.j5play.m3u.ui.theme.EvAmber
import com.j5play.m3u.ui.theme.EvBgDeep
import com.j5play.m3u.ui.theme.EvBorderHighlight
import com.j5play.m3u.ui.theme.EvBorderSubtle
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvEmerald
import com.j5play.m3u.ui.theme.EvIndigo
import com.j5play.m3u.ui.theme.EvRose
import com.j5play.m3u.ui.theme.EvSurface
import com.j5play.m3u.ui.theme.EvSurfaceElevated
import com.j5play.m3u.ui.theme.EvSurfaceHigh
import com.j5play.m3u.ui.theme.EvTextMuted
import com.j5play.m3u.ui.theme.EvTextPrimary
import com.j5play.m3u.ui.theme.EvTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Flagship EV Smart Dashboard (works with zero external OBD hardware using GPS + battery logging).
 * Displays real-world range minus customizable reserve %, 7-day distance/cost bars, speed-band
 * efficiency, Eco Driving Score gauge, live GPS trip recorder, and EV charge time/cost calculator.
 */
@Composable
fun EvDashboardScreen(
    viewModel: MainViewModel,
    onRequestLocationPermission: ((Boolean) -> Unit) -> Unit,
    onOpenEvChargersMap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val profile by viewModel.evProfile.collectAsState()
    val trips by viewModel.evTrips.collectAsState()
    val charges by viewModel.evCharges.collectAsState()
    val liveTrip by viewModel.liveEvTrip.collectAsState()

    val summary = remember(profile, trips, charges) {
        EvAnalyticsEngine.computeDashboardSummary(profile, trips, charges)
    }

    var showVehicleSettings by remember { mutableStateOf(false) }
    var showManualTripDialog by remember { mutableStateOf(false) }
    var showFinishTripDialog by remember { mutableStateOf(false) }
    var showChargeDialog by remember { mutableStateOf(false) }
    var chargerPowerKw by remember { mutableDoubleStateOf(50.0) }
    var chargeTargetSoc by remember { mutableIntStateOf(80) }

    if (showVehicleSettings) {
        EvVehicleSettingsDialog(
            profile = profile,
            onDismiss = { showVehicleSettings = false },
            onSave = { name, cap, rate, reserve, baseline ->
                viewModel.updateEvVehicleSettings(name, cap, rate, reserve, baseline)
                showVehicleSettings = false
            }
        )
    }

    if (showManualTripDialog) {
        ManualEvTripDialog(
            currentSoc = profile.currentSocPercent,
            onDismiss = { showManualTripDialog = false },
            onConfirm = { dist, startSoc, endSoc, avgSpeed, mins ->
                viewModel.addManualEvTrip(dist, startSoc, endSoc, avgSpeed, mins)
                showManualTripDialog = false
            }
        )
    }

    if (showFinishTripDialog && liveTrip.isTracking) {
        val estSocUsed = (liveTrip.distanceKm / summary.range.learnedKmPerPercent).roundToInt()
        val suggestedEndSoc = (liveTrip.startSocPercent - estSocUsed).coerceIn(0, liveTrip.startSocPercent)
        FinishGpsTripDialog(
            liveTrip = liveTrip,
            suggestedEndSoc = suggestedEndSoc,
            onDismiss = { showFinishTripDialog = false },
            onSave = { endSoc ->
                viewModel.finishEvGpsTrip(endSoc)
                showFinishTripDialog = false
            }
        )
    }

    if (showChargeDialog) {
        val est = EvAnalyticsEngine.estimateCharge(
            startSocPercent = profile.currentSocPercent,
            targetSocPercent = chargeTargetSoc.coerceAtLeast(profile.currentSocPercent),
            batteryCapacityKwh = profile.batteryCapacityKwh,
            chargerPowerKw = chargerPowerKw,
            rateBahtPerKwh = profile.electricityRateBahtPerKwh
        )
        AddEvChargeDialog(
            initialStartSoc = profile.currentSocPercent,
            initialEndSoc = chargeTargetSoc.coerceAtLeast(profile.currentSocPercent),
            suggestedKwh = est.energyKwh,
            suggestedCost = est.estimatedCostBaht,
            onDismiss = { showChargeDialog = false },
            onSave = { station, startSoc, endSoc, kwh, cost ->
                viewModel.addEvChargeRecord(station, startSoc, endSoc, kwh, cost)
                showChargeDialog = false
            }
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(EvBgDeep)
    ) {
        val isWide = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero Real-World Range & Battery Pack Card
            item {
                HeroEvBatteryCard(
                    profile = profile,
                    summary = summary,
                    onAdjustSoc = { delta -> viewModel.updateEvCurrentSoc(profile.currentSocPercent + delta) },
                    onSelectReserve = { viewModel.updateEvReservePercent(it) },
                    onOpenSettings = { showVehicleSettings = true }
                )
            }

            // 2. Live GPS Trip Recorder & Quick Actions
            item {
                LiveGpsTripCard(
                    liveTrip = liveTrip,
                    onStartGpsTrip = {
                        onRequestLocationPermission { granted ->
                            if (granted) {
                                viewModel.startEvGpsTrip(profile.currentSocPercent)
                            } else {
                                viewModel.showToastMessage("กรุณาอนุญาตสิทธิ์ตำแหน่ง (GPS) ก่อนเริ่มจับทริป")
                            }
                        }
                    },
                    onFinishGpsTrip = { showFinishTripDialog = true },
                    onCancelGpsTrip = { viewModel.cancelEvGpsTrip() },
                    onOpenManualTrip = { showManualTripDialog = true },
                    onOpenAddCharge = { showChargeDialog = true },
                    onOpenEvChargersMap = onOpenEvChargersMap
                )
            }

            // 3. Analytics Grid: 7-Day Distance/Cost + Speed-Band Efficiency
            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DailyDistanceCostCard(
                            summary = summary,
                            modifier = Modifier.weight(1f)
                        )
                        SpeedBandEfficiencyCard(
                            summary = summary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        DailyDistanceCostCard(summary = summary)
                        SpeedBandEfficiencyCard(summary = summary)
                    }
                }
            }

            // 4. Eco Driving Score + EV Charge Estimator
            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EcoScoreGaugeCard(
                            summary = summary,
                            modifier = Modifier.weight(1f)
                        )
                        EvChargeEstimatorCard(
                            profile = profile,
                            chargerPowerKw = chargerPowerKw,
                            targetSoc = chargeTargetSoc,
                            onSelectPowerKw = { chargerPowerKw = it },
                            onSelectTargetSoc = { chargeTargetSoc = it },
                            onLogCharge = { showChargeDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        EcoScoreGaugeCard(summary = summary)
                        EvChargeEstimatorCard(
                            profile = profile,
                            chargerPowerKw = chargerPowerKw,
                            targetSoc = chargeTargetSoc,
                            onSelectPowerKw = { chargerPowerKw = it },
                            onSelectTargetSoc = { chargeTargetSoc = it },
                            onLogCharge = { showChargeDialog = true }
                        )
                    }
                }
            }

            // 5. Recent Trips & Charge Log
            if (trips.isNotEmpty()) {
                item {
                    SectionHeader(title = "ประวัติทริปล่าสุด (${trips.size})")
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        trips.take(6).forEach { trip ->
                            TripHistoryRow(
                                trip = trip,
                                onDelete = { viewModel.deleteEvTrip(trip.id) }
                            )
                        }
                    }
                }
            }

            if (charges.isNotEmpty()) {
                item {
                    SectionHeader(title = "ประวัติการชาร์จ EV (${charges.size})")
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        charges.take(5).forEach { ch ->
                            ChargeHistoryRow(
                                charge = ch,
                                onDelete = { viewModel.deleteEvChargeRecord(ch.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun HeroEvBatteryCard(
    profile: EvVehicleProfile,
    summary: EvDashboardSummary,
    onAdjustSoc: (Int) -> Unit,
    onSelectReserve: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    val range = summary.range
    val socColor = when {
        range.currentSocPercent <= range.reservePercent -> EvRose
        range.currentSocPercent <= range.reservePercent + 15 -> EvAmber
        else -> EvEmerald
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0E2538), Color(0xFF13203A), Color(0xFF0B1220))
                )
            )
            .border(1.dp, EvBorderHighlight, RoundedCornerShape(24.dp))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Top bar: Vehicle badge + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconWell(icon = Icons.Rounded.DirectionsCar, tint = EvCyan, size = 36.dp, iconSize = 20.dp)
                    Column {
                        Text(
                            text = profile.vehicleName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${"%.1f".format(profile.batteryCapacityKwh)} kWh • ค่าไฟ ${"%.2f".format(profile.electricityRateBahtPerKwh)} ฿/หน่วย",
                            style = MaterialTheme.typography.labelSmall,
                            color = EvTextSecondary
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenSettings),
                    color = EvSurfaceHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = "ตั้งค่ารถ", tint = EvCyan, modifier = Modifier.size(16.dp))
                        Text("ตั้งค่ารถ", style = MaterialTheme.typography.labelMedium, color = EvCyan)
                    }
                }
            }

            // Big SoC % & Real-World Range
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${range.currentSocPercent}%",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = socColor,
                            lineHeight = 46.sp
                        )
                        Text(
                            text = "${"%.1f".format(range.remainingKwh)} kWh",
                            style = MaterialTheme.typography.labelLarge,
                            color = EvTextSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallSocStepButton("-5%", onClick = { onAdjustSoc(-5) })
                        SmallSocStepButton("-1%", onClick = { onAdjustSoc(-1) })
                        SmallSocStepButton("+1%", onClick = { onAdjustSoc(+1) })
                        SmallSocStepButton("+5%", onClick = { onAdjustSoc(+5) })
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "วิ่งได้จริง (หักสำรอง ${range.reservePercent}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = EvTextSecondary
                    )
                    Text(
                        text = "${range.usableRangeKm} กม.",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        lineHeight = 36.sp
                    )
                    Text(
                        text = if (range.isLearnedFromTrips) {
                            "เรียนรู้จริง 30 วัน: ${"%.2f".format(range.learnedKmPerPercent)} กม./1%"
                        } else {
                            "ค่าเริ่มต้น ${"%.1f".format(range.learnedKmPerPercent)} กม./1% (เต็ม ${range.totalRangeKm} กม.)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = EvCyan
                    )
                }
            }

            // Visual Segmented EV Battery Pack Bar (showing reserve buffer threshold)
            EvBatteryPackCanvas(
                socPercent = range.currentSocPercent,
                reservePercent = range.reservePercent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            )

            // Customizable Reserve Buffer Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "แบตสำรอง:",
                    style = MaterialTheme.typography.labelMedium,
                    color = EvTextSecondary
                )
                listOf(10, 15, 20, 25, 30).forEach { pct ->
                    FilterChip(
                        selected = profile.reservePercent == pct,
                        onClick = { onSelectReserve(pct) },
                        label = { Text("$pct%") }
                    )
                }
            }

            // Bottom Today Summary Strip
            Surface(
                color = Color(0x880B1322),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "วันนี้ขับ ${"%.1f".format(summary.todayDistanceKm)} กม. • ใช้แบต ${summary.todaySocUsedPercent}% • ค่าไฟ ~${"%.0f".format(summary.todayCostBaht)} ฿ • เฉลี่ย ${"%.2f".format(summary.avgCostPerKmBaht)} ฿/กม.",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = EvTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SmallSocStepButton(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = EvSurfaceHigh
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = EvTextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EvBatteryPackCanvas(
    socPercent: Int,
    reservePercent: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cells = 20
        val gap = 4.dp.toPx()
        val cellWidth = (size.width - gap * (cells - 1)) / cells
        val cellHeight = size.height
        val filledCells = (socPercent / 5f).coerceIn(0f, cells.toFloat())
        val reserveCells = (reservePercent / 5f).coerceIn(0f, cells.toFloat())

        for (i in 0 until cells) {
            val left = i * (cellWidth + gap)
            val isFilled = i < filledCells
            val isReserveCell = i < reserveCells
            val color = when {
                isFilled && isReserveCell -> EvAmber
                isFilled -> EvEmerald
                isReserveCell -> EvRose.copy(alpha = 0.22f)
                else -> Color.White.copy(alpha = 0.08f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(left, 2.dp.toPx()),
                size = Size(cellWidth, cellHeight - 4.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }

        // Reserve threshold marker line
        if (reservePercent in 5..40) {
            val markerX = (reservePercent / 100f) * size.width
            drawLine(
                color = Color.White.copy(alpha = 0.75f),
                start = Offset(markerX, 0f),
                end = Offset(markerX, cellHeight),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun LiveGpsTripCard(
    liveTrip: LiveEvTripState,
    onStartGpsTrip: () -> Unit,
    onFinishGpsTrip: () -> Unit,
    onCancelGpsTrip: () -> Unit,
    onOpenManualTrip: () -> Unit,
    onOpenAddCharge: () -> Unit,
    onOpenEvChargersMap: (() -> Unit)?
) {
    GlassCard(
        contentPadding = 14.dp,
        cornerRadius = 20.dp,
        borderColor = if (liveTrip.isTracking) EvEmerald.copy(alpha = 0.6f) else EvBorderSubtle
    ) {
        if (liveTrip.isTracking) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(EvEmerald)
                        )
                        Text(
                            text = "กำลังจับทริปด้วย GPS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = EvEmerald
                        )
                    }
                    Text(
                        text = liveTrip.gpsStatusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = EvTextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniMetricTile("ระยะทาง", "${"%.2f".format(liveTrip.distanceKm)} กม.", EvCyan, Modifier.weight(1f))
                    MiniMetricTile("ความเร็ว", "${liveTrip.currentSpeedKmh.roundToInt()} กม./ชม.", Color.White, Modifier.weight(1f))
                    MiniMetricTile("เวลา", CinemaTimeFormat.formatTimestamp(liveTrip.durationSeconds), EvAmber, Modifier.weight(1f))
                    MiniMetricTile("Eco", "${liveTrip.liveEcoScore}", EvEmerald, Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onFinishGpsTrip,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EvEmerald)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("จบทริป & บันทึก % แบต", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onCancelGpsTrip,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("ยกเลิก", color = EvRose)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onStartGpsTrip,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("เริ่มจับทริป GPS")
                }
                OutlinedButton(
                    onClick = onOpenManualTrip,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("จดทริปเอง")
                }
                OutlinedButton(
                    onClick = onOpenAddCharge,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = EvEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("จดการชาร์จ")
                }
                if (onOpenEvChargersMap != null) {
                    OutlinedButton(
                        onClick = onOpenEvChargersMap,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.EvStation, contentDescription = null, tint = EvAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("หาตู้ชาร์จ")
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(EvSurfaceElevated)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = EvTextSecondary, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DailyDistanceCostCard(
    summary: EvDashboardSummary,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp, cornerRadius = 20.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ระยะทาง & ค่าไฟ 7 วันล่าสุด",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = EvTextPrimary
            )
            Text(
                text = "รวม ${"%.1f".format(summary.totalDistance7dKm)} กม.",
                style = MaterialTheme.typography.labelMedium,
                color = EvCyan,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniMetricTile("วันนี้", "${"%.1f".format(summary.todayDistanceKm)} กม.", EvCyan, Modifier.weight(1f))
            MiniMetricTile("ค่าไฟวันนี้", "${"%.1f".format(summary.todayCostBaht)} ฿", EvAmber, Modifier.weight(1f))
            MiniMetricTile("ค่าไฟเฉลี่ย", "${"%.2f".format(summary.avgCostPerKmBaht)} ฿/กม.", EvEmerald, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        SevenDayBarChart(points = summary.daily7dPoints)
    }
}

@Composable
private fun SevenDayBarChart(points: List<EvDailyDistancePoint>) {
    val maxKm = (points.maxOfOrNull { it.distanceKm } ?: 0.0).coerceAtLeast(10.0)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEach { pt ->
            val ratio = (pt.distanceKm / maxKm).toFloat().coerceIn(0.06f, 1f)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (pt.distanceKm >= 0.5) "${pt.distanceKm.roundToInt()}" else "0",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pt.isToday) EvCyan else EvTextSecondary,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height((66f * ratio).dp)
                        .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(
                            if (pt.isToday) {
                                Brush.verticalGradient(listOf(EvCyan, EvIndigo))
                            } else if (pt.distanceKm > 0.0) {
                                Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))
                            } else {
                                Brush.verticalGradient(listOf(EvSurfaceHigh, EvSurfaceHigh))
                            }
                        )
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = if (pt.isToday) "วันนี้" else pt.dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pt.isToday) Color.White else EvTextMuted,
                    fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun SpeedBandEfficiencyCard(
    summary: EvDashboardSummary,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp, cornerRadius = 20.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = EvCyan, modifier = Modifier.size(18.dp))
                Text(
                    text = "กม. ต่อแบต 1% ตามย่านความเร็ว",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = EvTextPrimary
                )
            }
            val delta = summary.efficiencyDeltaPercent
            if (delta != null) {
                val positive = delta >= 0.0
                Text(
                    text = "${if (positive) "+" else ""}${"%.1f".format(delta)}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (positive) EvEmerald else EvAmber,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "7 วันล่าสุด (${"%.2f".format(summary.kmPerPercent7d)} กม./%) เทียบ 30 วัน (${"%.2f".format(summary.kmPerPercent30d)} กม./%)",
            style = MaterialTheme.typography.labelSmall,
            color = EvTextSecondary
        )
        Spacer(Modifier.height(10.dp))

        val maxVal = summary.speedBandMetrics
            .flatMap { listOfNotNull(it.kmPerPercent7d, it.kmPerPercent30d) }
            .maxOrNull()
            ?.coerceAtLeast(4.5) ?: 5.0

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            summary.speedBandMetrics.forEach { metric ->
                SpeedBandBarRow(metric = metric, maxKmPerPct = maxVal)
            }
        }
    }
}

@Composable
private fun SpeedBandBarRow(
    metric: EvSpeedBandEfficiency,
    maxKmPerPct: Double
) {
    val val7 = metric.kmPerPercent7d
    val val30 = metric.kmPerPercent30d
    val primaryVal = val7 ?: val30

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = metric.band.label,
            modifier = Modifier.width(42.dp),
            style = MaterialTheme.typography.labelSmall,
            color = EvTextSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val w7 = if (val7 != null) (val7 / maxKmPerPct).toFloat().coerceIn(0.08f, 1f) else 0f
            val w30 = if (val30 != null) (val30 / maxKmPerPct).toFloat().coerceIn(0.08f, 1f) else 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(EvSurfaceElevated)
            ) {
                if (w7 > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(w7)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(listOf(EvCyan, Color(0xFF2563EB))))
                    )
                } else if (w30 > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(w30)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(EvAmber.copy(alpha = 0.75f))
                    )
                }
            }
            if (w7 > 0f && w30 > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(w30)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(EvAmber.copy(alpha = 0.72f))
                )
            }
        }
        Text(
            text = if (primaryVal != null) "${"%.2f".format(primaryVal)}" else "—",
            modifier = Modifier.width(38.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (primaryVal != null) Color.White else EvTextMuted,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun EcoScoreGaugeCard(
    summary: EvDashboardSummary,
    modifier: Modifier = Modifier
) {
    val scoreColor = when {
        summary.avgEcoScore >= 88 -> EvEmerald
        summary.avgEcoScore >= 72 -> EvAmber
        else -> EvRose
    }

    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp, cornerRadius = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Eco, contentDescription = null, tint = scoreColor, modifier = Modifier.size(19.dp))
            Text(
                text = "คะแนนขับขี่ประหยัด (Eco Score)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = EvTextPrimary
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = Color.White.copy(alpha = 0.09f),
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = stroke
                    )
                    val sweep = (summary.avgEcoScore / 100f).coerceIn(0f, 1f) * 260f
                    drawArc(
                        color = scoreColor,
                        startAngle = 140f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${summary.avgEcoScore}",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scoreColor
                    )
                    Text("เต็ม 100", style = MaterialTheme.typography.labelSmall, color = EvTextMuted, fontSize = 10.sp)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = summary.ecoGradeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = scoreColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• เบรกแรง (7 วัน): ${summary.totalHardBrakes7d} ครั้ง\n" +
                        "• เร่งแรง (7 วัน): ${summary.totalHardAccels7d} ครั้ง\n" +
                        "• ความเร็วเฉลี่ยวันนี้: ${summary.todayAvgSpeedKmh.roundToInt()} กม./ชม.",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary
                )
            }
        }
    }
}

@Composable
private fun EvChargeEstimatorCard(
    profile: EvVehicleProfile,
    chargerPowerKw: Double,
    targetSoc: Int,
    onSelectPowerKw: (Double) -> Unit,
    onSelectTargetSoc: (Int) -> Unit,
    onLogCharge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTarget = targetSoc.coerceAtLeast(profile.currentSocPercent)
    val estimate = remember(profile, chargerPowerKw, safeTarget) {
        EvAnalyticsEngine.estimateCharge(
            startSocPercent = profile.currentSocPercent,
            targetSocPercent = safeTarget,
            batteryCapacityKwh = profile.batteryCapacityKwh,
            chargerPowerKw = chargerPowerKw,
            rateBahtPerKwh = profile.electricityRateBahtPerKwh
        )
    }

    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp, cornerRadius = 20.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = EvAmber, modifier = Modifier.size(19.dp))
                Text(
                    text = "คำนวณเวลา & ค่าชาร์จ EV",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = EvTextPrimary
                )
            }
            Text(
                text = "${profile.currentSocPercent}% → $safeTarget%",
                style = MaterialTheme.typography.labelLarge,
                color = EvCyan,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ตู้:", style = MaterialTheme.typography.labelSmall, color = EvTextSecondary)
            listOf(7.0 to "AC 7kW", 50.0 to "DC 50kW", 80.0 to "DC 80kW", 120.0 to "DC 120kW").forEach { (kw, label) ->
                FilterChip(
                    selected = chargerPowerKw == kw,
                    onClick = { onSelectPowerKw(kw) },
                    label = { Text(label) }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("เป้า:", style = MaterialTheme.typography.labelSmall, color = EvTextSecondary)
            listOf(80, 90, 100).forEach { pct ->
                FilterChip(
                    selected = targetSoc == pct,
                    onClick = { onSelectTargetSoc(pct) },
                    label = { Text("$pct%") }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniMetricTile("เวลาประมาณ", "${estimate.estimatedMinutes} นาที", EvCyan, Modifier.weight(1f))
            MiniMetricTile("พลังงาน", "${"%.1f".format(estimate.energyKwh)} kWh", EvEmerald, Modifier.weight(1f))
            MiniMetricTile("ค่าไฟประมาณ", "${"%.0f".format(estimate.estimatedCostBaht)} ฿", EvAmber, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onLogCharge,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = EvEmerald, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("บันทึกประวัติการชาร์จนี้")
        }
    }
}

@Composable
private fun TripHistoryRow(trip: EvTripRecord, onDelete: () -> Unit) {
    val dateLabel = remember(trip.endedAtMillis) {
        SimpleDateFormat("d MMM HH:mm", Locale("th", "TH")).format(Date(trip.endedAtMillis))
    }
    GlassCard(contentPadding = 12.dp, cornerRadius = 16.dp) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconWell(icon = Icons.Rounded.MyLocation, tint = EvCyan, size = 36.dp, iconSize = 18.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${"%.1f".format(trip.distanceKm)} กม. • แบต ${trip.startSocPercent}% → ${trip.endSocPercent}% (-${trip.socUsedPercent}%)",
                    style = MaterialTheme.typography.titleSmall,
                    color = EvTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dateLabel • เฉลี่ย ${trip.avgSpeedKmh.roundToInt()} กม./ชม. • Eco ${trip.ecoScore} • ~${"%.0f".format(trip.costBaht)} ฿",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ChargeHistoryRow(charge: EvChargeRecord, onDelete: () -> Unit) {
    val dateLabel = remember(charge.timestampMillis) {
        SimpleDateFormat("d MMM HH:mm", Locale("th", "TH")).format(Date(charge.timestampMillis))
    }
    GlassCard(contentPadding = 12.dp, cornerRadius = 16.dp) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconWell(icon = Icons.Rounded.EvStation, tint = EvEmerald, size = 36.dp, iconSize = 18.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${charge.stationName} (${charge.startSocPercent}% → ${charge.endSocPercent}%)",
                    style = MaterialTheme.typography.titleSmall,
                    color = EvTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dateLabel • ${"%.1f".format(charge.energyKwh)} kWh • ${"%.0f".format(charge.costBaht)} ฿ (${"%.2f".format(charge.rateBahtPerKwh)} ฿/หน่วย)",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun FinishGpsTripDialog(
    liveTrip: LiveEvTripState,
    suggestedEndSoc: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var endSoc by remember(suggestedEndSoc) { mutableIntStateOf(suggestedEndSoc) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("จบทริป — ยืนยัน % แบตปลายทาง") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ระยะทาง ${"%.2f".format(liveTrip.distanceKm)} กม. • แบตเริ่ม ${liveTrip.startSocPercent}% • Eco ${liveTrip.liveEcoScore}",
                    style = MaterialTheme.typography.bodySmall,
                    color = EvCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { endSoc = (endSoc - 1).coerceAtLeast(0) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "-1%")
                    }
                    Text(
                        text = "$endSoc%",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = EvEmerald
                    )
                    IconButton(onClick = { endSoc = (endSoc + 1).coerceAtMost(liveTrip.startSocPercent) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "+1%")
                    }
                }
                Slider(
                    value = endSoc.toFloat(),
                    onValueChange = { endSoc = it.roundToInt() },
                    valueRange = 0f..liveTrip.startSocPercent.coerceAtLeast(1).toFloat()
                )
                Text(
                    text = "ใช้แบตไป ${(liveTrip.startSocPercent - endSoc).coerceAtLeast(0)}% — ระบบจะนำไปคำนวณระยะทางวิ่งได้จริงอัตโนมัติ",
                    style = MaterialTheme.typography.labelSmall,
                    color = EvTextSecondary
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(endSoc) }) { Text("บันทึกทริป") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("กลับไปจับต่อ") }
        }
    )
}

@Composable
private fun ManualEvTripDialog(
    currentSoc: Int,
    onDismiss: () -> Unit,
    onConfirm: (distanceKm: Double, startSoc: Int, endSoc: Int, avgSpeed: Double, durationMin: Int) -> Unit
) {
    var distText by remember { mutableStateOf("25.0") }
    var startSocText by remember { mutableStateOf(currentSoc.toString()) }
    var endSocText by remember { mutableStateOf((currentSoc - 7).coerceAtLeast(0).toString()) }
    var speedText by remember { mutableStateOf("55") }
    var minsText by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("จดทริปการขับขี่ EV") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = distText,
                    onValueChange = { distText = it },
                    label = { Text("ระยะทาง (กม.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startSocText,
                        onValueChange = { startSocText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("แบตเริ่ม (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = endSocText,
                        onValueChange = { endSocText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("แบตจบ (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = speedText,
                        onValueChange = { speedText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("ความเร็วเฉลี่ย") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("เวลา (นาที)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    distText.toDoubleOrNull() ?: 0.0,
                    startSocText.toIntOrNull() ?: currentSoc,
                    endSocText.toIntOrNull() ?: currentSoc,
                    speedText.toDoubleOrNull() ?: 50.0,
                    minsText.toIntOrNull() ?: 20
                )
            }) { Text("บันทึก") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@Composable
private fun AddEvChargeDialog(
    initialStartSoc: Int,
    initialEndSoc: Int,
    suggestedKwh: Double,
    suggestedCost: Double,
    onDismiss: () -> Unit,
    onSave: (station: String, startSoc: Int, endSoc: Int, kwh: Double, cost: Double) -> Unit
) {
    var station by remember { mutableStateOf("PTT EV Station PluZ") }
    var startText by remember { mutableStateOf(initialStartSoc.toString()) }
    var endText by remember { mutableStateOf(initialEndSoc.toString()) }
    var kwhText by remember { mutableStateOf("%.1f".format(suggestedKwh)) }
    var costText by remember { mutableStateOf("%.0f".format(suggestedCost)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("บันทึกประวัติการชาร์จ EV") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = station,
                    onValueChange = { station = it },
                    label = { Text("ชื่อสถานี / ชาร์จบ้าน") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("แบตเริ่ม (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("แบตจบ (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kwhText,
                        onValueChange = { kwhText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("หน่วยไฟ (kWh)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("ค่าไฟ (บาท)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    station,
                    startText.toIntOrNull() ?: initialStartSoc,
                    endText.toIntOrNull() ?: initialEndSoc,
                    kwhText.toDoubleOrNull() ?: 0.0,
                    costText.toDoubleOrNull() ?: 0.0
                )
            }) { Text("บันทึก") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@Composable
private fun EvVehicleSettingsDialog(
    profile: EvVehicleProfile,
    onDismiss: () -> Unit,
    onSave: (name: String, capKwh: Double, rateBaht: Double, reservePct: Int, baselineKmPerPct: Double) -> Unit
) {
    var name by remember(profile) { mutableStateOf(profile.vehicleName) }
    var capText by remember(profile) { mutableStateOf(profile.batteryCapacityKwh.toString()) }
    var rateText by remember(profile) { mutableStateOf(profile.electricityRateBahtPerKwh.toString()) }
    var reserveText by remember(profile) { mutableStateOf(profile.reservePercent.toString()) }
    var baseKmText by remember(profile) { mutableStateOf(profile.baselineKmPerPercent.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("ตั้งค่าข้อมูลรถ EV") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("ชื่อรุ่นรถ") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = capText,
                        onValueChange = { capText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("ความจุแบต (kWh)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("ค่าไฟ (฿/kWh)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reserveText,
                        onValueChange = { reserveText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("แบตสำรอง (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = baseKmText,
                        onValueChange = { baseKmText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("ค่าเริ่มต้น กม./1%") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    name,
                    capText.toDoubleOrNull() ?: profile.batteryCapacityKwh,
                    rateText.toDoubleOrNull() ?: profile.electricityRateBahtPerKwh,
                    reserveText.toIntOrNull() ?: profile.reservePercent,
                    baseKmText.toDoubleOrNull() ?: profile.baselineKmPerPercent
                )
            }) { Text("บันทึก") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}
