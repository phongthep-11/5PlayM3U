package com.j5play.m3u.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.j5play.m3u.R
import com.j5play.m3u.data.CinemaTimeFormat
import com.j5play.m3u.ev.EvAnalyticsEngine
import com.j5play.m3u.ev.EvChargeRecord
import com.j5play.m3u.ev.EvDailyDistancePoint
import com.j5play.m3u.ev.EvDashboardSummary
import com.j5play.m3u.ev.EvSpeedBand
import com.j5play.m3u.ev.EvSpeedBandEfficiency
import com.j5play.m3u.ev.EvTripPlanInput
import com.j5play.m3u.ev.EvTripPlanResult
import com.j5play.m3u.ev.EvTripRecord
import com.j5play.m3u.ev.EvTripSpeedProfile
import com.j5play.m3u.ev.EvVehicleProfile
import com.j5play.m3u.ev.LiveEvTripState
import com.j5play.m3u.ui.theme.EvCyan
import com.j5play.m3u.ui.theme.EvEmerald
import com.j5play.m3u.ui.theme.EvSurfaceElevated
import com.j5play.m3u.ui.theme.EvTextMuted
import com.j5play.m3u.ui.theme.EvTextPrimary
import com.j5play.m3u.ui.theme.EvTextSecondary
import com.j5play.m3u.ui.theme.J5Palette
import com.j5play.m3u.ui.theme.LocalJ5Palette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private data class EvDashPalette(
    val isLight: Boolean,
    val bg: Color,
    val card: Color,
    val surfaceSoft: Color,
    val surfaceControl: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val blue: Color,
    val blueDark: Color,
    val gold: Color,
    val goldDark: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val rose: Color,
    val trackBg: Color
)

private fun evDashPaletteFrom(global: J5Palette): EvDashPalette = EvDashPalette(
    isLight = global.isLight,
    bg = global.bg,
    card = global.surface,
    surfaceSoft = global.surfaceElevated,
    surfaceControl = global.surfaceHigh,
    border = global.borderSubtle,
    textPrimary = global.textPrimary,
    textSecondary = global.textSecondary,
    textMuted = global.textMuted,
    blue = global.blue,
    blueDark = global.blueDark,
    gold = global.amber,
    goldDark = global.amberDark,
    emerald = global.emerald,
    emeraldSoft = global.emeraldSoft,
    rose = global.rose,
    trackBg = global.trackBg
)

private val RESERVE_STEPS = listOf(10, 15, 20, 25, 30)

/**
 * OEM-Style 5-Page EV Smart Dashboard (Frost-Pearl Light & Obsidian Dark themes).
 * Works without any OBD hardware by combining GPS trip telemetry + 1-tap SoC/charge tracking.
 */
@Composable
fun EvDashboardScreen(
    viewModel: MainViewModel,
    onRequestLocationPermission: ((Boolean) -> Unit) -> Unit,
    onOpenEvChargersMap: (() -> Unit)? = null,
    onOpenQuickUrl: ((url: String, title: String, desktop: Boolean) -> Unit)? = null,
    onOpenM3uLibrary: (() -> Unit)? = null,
    onStartVoiceCommand: (() -> Unit)? = null,
    onOpenPassengerCast: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val profile by viewModel.evProfile.collectAsState()
    val trips by viewModel.evTrips.collectAsState()
    val charges by viewModel.evCharges.collectAsState()
    val liveTrip by viewModel.liveEvTrip.collectAsState()

    val globalPalette = LocalJ5Palette.current
    val palette = remember(globalPalette) {
        evDashPaletteFrom(globalPalette)
    }
    val summary = remember(profile, trips, charges) {
        EvAnalyticsEngine.computeDashboardSummary(profile, trips, charges)
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 6 })
    val scope = rememberCoroutineScope()
    val requestedEvPage by viewModel.requestedEvPage.collectAsState()
    val openFinishTripRequest by viewModel.openFinishTripRequest.collectAsState()

    LaunchedEffect(requestedEvPage) {
        val target = requestedEvPage
        if (target != null) {
            pagerState.animateScrollToPage(target.coerceIn(0, 5))
            viewModel.clearRequestedEvPage()
        }
    }

    var showVehicleSettings by remember { mutableStateOf(false) }
    var showManualTripDialog by remember { mutableStateOf(false) }
    var showFinishTripDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openFinishTripRequest, liveTrip.isTracking) {
        if (openFinishTripRequest && liveTrip.isTracking) {
            showFinishTripDialog = true
            viewModel.consumeOpenFinishTripDialog()
        } else if (openFinishTripRequest) {
            viewModel.consumeOpenFinishTripDialog()
        }
    }
    var showChargeDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var chargerPowerKw by remember { mutableDoubleStateOf(50.0) }
    var chargeTargetSoc by remember { mutableIntStateOf(80) }

    val goToPage: (Int) -> Unit = { idx ->
        scope.launch {
            pagerState.animateScrollToPage(idx.coerceIn(0, 5))
        }
    }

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

    if (showHistoryDialog) {
        EvHistoryListDialog(
            trips = trips,
            charges = charges,
            onDeleteTrip = { viewModel.deleteEvTrip(it) },
            onDeleteCharge = { viewModel.deleteEvChargeRecord(it) },
            onDismiss = { showHistoryDialog = false }
        )
    }

    val startOrFinishGpsTrip: () -> Unit = {
        if (liveTrip.isTracking) {
            showFinishTripDialog = true
        } else {
            onRequestLocationPermission { granted ->
                if (granted) {
                    viewModel.startEvGpsTrip(profile.currentSocPercent)
                } else {
                    viewModel.showToastMessage("กรุณาอนุญาตสิทธิ์ตำแหน่ง (GPS) ก่อนเริ่มจับทริป")
                }
            }
        }
    }

    val cycleReservePercent: () -> Unit = {
        val idx = RESERVE_STEPS.indexOf(profile.reservePercent)
        val next = RESERVE_STEPS[(idx + 1) % RESERVE_STEPS.size]
        viewModel.updateEvReservePercent(next)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        val isWide = maxWidth >= 560.dp
        val isVeryShort = maxHeight < 430.dp

        val pagerBlock: @Composable (Modifier) -> Unit = { pagerMod ->
            HorizontalPager(
                state = pagerState,
                modifier = pagerMod,
                pageSpacing = 12.dp
            ) { page ->
                when (page) {
                    0 -> Page0HeroCutawayCard(
                        profile = profile,
                        summary = summary,
                        liveTrip = liveTrip,
                        palette = palette,
                        isWide = isWide,
                        onAdjustSoc = { delta -> viewModel.updateEvCurrentSoc(profile.currentSocPercent + delta) },
                        onNextPage = { goToPage(1) }
                    )
                    1 -> Page1SpeedBandComparisonCard(
                        summary = summary,
                        palette = palette,
                        isWide = isWide,
                        onGoHome = { goToPage(0) },
                        onNextPage = { goToPage(2) }
                    )
                    2 -> Page2TodayRingAnd7dChartCard(
                        summary = summary,
                        palette = palette,
                        isWide = isWide,
                        onGoHome = { goToPage(0) },
                        onNextPage = { goToPage(3) }
                    )
                    3 -> Page3DailyTrendAndChargeCard(
                        profile = profile,
                        summary = summary,
                        palette = palette,
                        isWide = isWide,
                        chargerPowerKw = chargerPowerKw,
                        targetSoc = chargeTargetSoc,
                        onSelectPowerKw = { chargerPowerKw = it },
                        onSelectTargetSoc = { chargeTargetSoc = it },
                        onLogCharge = { showChargeDialog = true },
                        onGoHome = { goToPage(0) },
                        onNextPage = { goToPage(4) }
                    )
                    4 -> Page4EcoScoreAndSpeedShareCard(
                        summary = summary,
                        tripCount = trips.size,
                        chargeCount = charges.size,
                        palette = palette,
                        isWide = isWide,
                        onOpenHistory = { showHistoryDialog = true },
                        onGoHome = { goToPage(0) },
                        onNextPage = { goToPage(5) }
                    )
                    else -> Page5EvTripPlannerCard(
                        profile = profile,
                        trips = trips,
                        palette = palette,
                        isWide = isWide,
                        onOpenMapsUrl = { url, title ->
                            if (onOpenQuickUrl != null) {
                                onOpenQuickUrl(url, title, false)
                            } else {
                                onOpenEvChargersMap?.invoke()
                            }
                        },
                        onGoHome = { goToPage(0) }
                    )
                }
            }
        }

        val dockBlock: @Composable () -> Unit = {
            OemBottomCockpitDock(
                profile = profile,
                summary = summary,
                liveTrip = liveTrip,
                palette = palette,
                currentPage = pagerState.currentPage,
                totalHistoryCount = trips.size + charges.size,
                onSelectPage = goToPage,
                onToggleTheme = { viewModel.toggleEvDashboardLightTheme() },
                onOpenSettings = { showVehicleSettings = true },
                onStartOrFinishGps = startOrFinishGpsTrip,
                onCancelGps = { viewModel.cancelEvGpsTrip() },
                onOpenManualTrip = { showManualTripDialog = true },
                onOpenAddCharge = { showChargeDialog = true },
                onOpenTripPlanner = { goToPage(5) },
                onCycleReserve = cycleReservePercent,
                onOpenEvChargersMap = onOpenEvChargersMap,
                onOpenHistory = { showHistoryDialog = true },
                onOpenQuickUrl = onOpenQuickUrl,
                onOpenM3uLibrary = onOpenM3uLibrary,
                onStartVoiceCommand = onStartVoiceCommand,
                onOpenPassengerCast = onOpenPassengerCast
            )
        }

        if (isVeryShort) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pagerBlock(Modifier.fillMaxWidth().height(320.dp))
                dockBlock()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pagerBlock(Modifier.fillMaxWidth().weight(1f))
                dockBlock()
            }
        }
    }
}

// =========================================================================
// PAGE 0: Hero Battery % + Real-World Range + 3D Cutaway EV SUV Graphic
// =========================================================================

@Composable
private fun Page0HeroCutawayCard(
    profile: EvVehicleProfile,
    summary: EvDashboardSummary,
    liveTrip: LiveEvTripState,
    palette: EvDashPalette,
    isWide: Boolean,
    onAdjustSoc: (Int) -> Unit,
    onNextPage: () -> Unit
) {
    val range = summary.range
    val socColor = when {
        range.currentSocPercent <= range.reservePercent -> palette.rose
        range.currentSocPercent <= range.reservePercent + 12 -> palette.gold
        else -> palette.textPrimary
    }

    OemPageCard(palette = palette) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroBatteryLeftInfo(
                            range = range,
                            liveTrip = liveTrip,
                            socColor = socColor,
                            palette = palette,
                            onAdjustSoc = onAdjustSoc,
                            modifier = Modifier.weight(0.95f)
                        )
                        HeroCutawayVehicleShowcase(
                            range = range,
                            palette = palette,
                            modifier = Modifier.weight(1.45f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${range.currentSocPercent}%",
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = socColor,
                                    lineHeight = 50.sp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (liveTrip.isTracking) palette.emerald else palette.textMuted)
                                    )
                                    Text(
                                        text = if (liveTrip.isTracking) {
                                            "กำลังขับ • ${liveTrip.currentSpeedKmh.roundToInt()} กม./ชม."
                                        } else {
                                            "จอดอยู่ • ${profile.vehicleName}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${range.usableRangeKm} กม.",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.emerald
                                )
                                Text(
                                    text = if (range.isLearnedFromTrips) {
                                        "ขับจริง 30 วัน • สำรอง ${range.reservePercent}%"
                                    } else {
                                        "ค่าเริ่มต้น • สำรอง ${range.reservePercent}%"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                                Spacer(Modifier.height(6.dp))
                                SocAdjustChipRow(palette = palette, onAdjustSoc = onAdjustSoc)
                            }
                        }

                        HeroCutawayVehicleShowcase(
                            range = range,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            OemCardFooterStrip(
                palette = palette,
                leftText = "วันนี้ขับ ${"%.1f".format(summary.todayDistanceKm)} กม. • ใช้แบต ${summary.todaySocUsedPercent}% • ค่าไฟ ~${"%.0f".format(summary.todayCostBaht)} ฿",
                showHomeButton = false,
                onGoHome = {},
                showNextButton = true,
                nextLabel = "ปัดดูต่อ",
                onNext = onNextPage
            )
        }
    }
}

@Composable
private fun HeroBatteryLeftInfo(
    range: com.j5play.m3u.ev.EvRangeEstimate,
    liveTrip: LiveEvTripState,
    socColor: Color,
    palette: EvDashPalette,
    onAdjustSoc: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "${range.currentSocPercent}%",
            fontSize = 54.sp,
            fontWeight = FontWeight.ExtraBold,
            color = socColor,
            lineHeight = 56.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (liveTrip.isTracking) palette.emerald else palette.textMuted)
            )
            Text(
                text = if (liveTrip.isTracking) {
                    "กำลังขับ • ${liveTrip.currentSpeedKmh.roundToInt()} กม./ชม."
                } else {
                    "จอดอยู่"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${range.usableRangeKm} กม.",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.emerald
        )
        Text(
            text = if (range.isLearnedFromTrips) {
                "ตามการขับจริง 30 วัน • ปรับสำรอง ${range.reservePercent}%"
            } else {
                "ค่าเริ่มต้น ${"%.1f".format(range.learnedKmPerPercent)} กม./% • ปรับสำรอง ${range.reservePercent}%"
            },
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            lineHeight = 15.sp
        )
        Spacer(Modifier.height(8.dp))
        SocAdjustChipRow(palette = palette, onAdjustSoc = onAdjustSoc)
    }
}

@Composable
private fun SocAdjustChipRow(
    palette: EvDashPalette,
    onAdjustSoc: (Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        listOf(-5 to "-5", -1 to "-1", +1 to "+1", +5 to "+5").forEach { (delta, label) ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surfaceSoft)
                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                    .clickable { onAdjustSoc(delta) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
        }
    }
}

@Composable
private fun HeroCutawayVehicleShowcase(
    range: com.j5play.m3u.ev.EvRangeEstimate,
    palette: EvDashPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 135.dp, max = 215.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (palette.isLight) Color.White else Color(0xFFF3F6FA))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ev_car_cutaway),
                contentDescription = "กราฟิกรถ EV และชุดแบตเตอรี่",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Sleek Segmented Battery Bar with Reserve Marker
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EvBatteryPackStripCanvas(
                socPercent = range.currentSocPercent,
                reservePercent = range.reservePercent,
                palette = palette,
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
            )
            Text(
                text = "ใช้ได้ ${range.usablePercent}% / เต็ม ${range.totalRangeKm} กม.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun EvBatteryPackStripCanvas(
    socPercent: Int,
    reservePercent: Int,
    palette: EvDashPalette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cells = 20
        val gap = 3.dp.toPx()
        val cellW = (size.width - gap * (cells - 1)) / cells
        val cellH = size.height
        val filled = (socPercent / 5f).coerceIn(0f, cells.toFloat())
        val reserve = (reservePercent / 5f).coerceIn(0f, cells.toFloat())

        for (i in 0 until cells) {
            val left = i * (cellW + gap)
            val isFilled = i < filled
            val isReserve = i < reserve
            val c = when {
                isFilled && isReserve -> palette.gold
                isFilled -> palette.emerald
                isReserve -> palette.rose.copy(alpha = 0.25f)
                else -> palette.trackBg
            }
            drawRoundRect(
                color = c,
                topLeft = Offset(left, 1.dp.toPx()),
                size = Size(cellW, cellH - 2.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }

        if (reservePercent in 5..40) {
            val markerX = (reservePercent / 100f) * size.width
            drawLine(
                color = palette.textPrimary.copy(alpha = 0.65f),
                start = Offset(markerX, 0f),
                end = Offset(markerX, cellH),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

// =========================================================================
// PAGE 1: Speed-Band Efficiency (km per 1% SoC) — 7 Days Blue vs 30 Days Gold
// =========================================================================

@Composable
private fun Page1SpeedBandComparisonCard(
    summary: EvDashboardSummary,
    palette: EvDashPalette,
    isWide: Boolean,
    onGoHome: () -> Unit,
    onNextPage: () -> Unit
) {
    val displayBands = remember(summary.speedBandMetrics) {
        summary.speedBandMetrics.filter { it.band != EvSpeedBand.BAND_95_PLUS }
    }
    val band95Plus = remember(summary.speedBandMetrics) {
        summary.speedBandMetrics.firstOrNull { it.band == EvSpeedBand.BAND_95_PLUS }
    }
    val maxVal = remember(summary.speedBandMetrics) {
        summary.speedBandMetrics
            .flatMap { listOfNotNull(it.kmPerPercent7d, it.kmPerPercent30d) }
            .maxOrNull()
            ?.coerceAtLeast(4.2) ?: 4.5
    }

    OemPageCard(palette = palette) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Legend Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LegendSwatch(palette.blue, "7 วันล่าสุด", palette)
                        LegendSwatch(palette.gold, "30 วันก่อนหน้า", palette)
                    }
                    Text(
                        text = "กม. ต่อแบต 1% • ความเร็ว กม./ชม.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.75f),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            displayBands.forEach { metric ->
                                OemDualSpeedBandRow(metric = metric, maxVal = maxVal, palette = palette)
                            }
                            if (band95Plus != null) {
                                val has95 = band95Plus.kmPerPercent7d != null || band95Plus.kmPerPercent30d != null
                                if (has95) {
                                    OemDualSpeedBandRow(metric = band95Plus, maxVal = maxVal, palette = palette)
                                } else {
                                    Text(
                                        text = "กำลังเก็บข้อมูลย่านความเร็ว: 95+ กม./ชม.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }

                        EfficiencyHighlightSideCard(
                            summary = summary,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    EfficiencyHighlightSideCard(
                        summary = summary,
                        palette = palette,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        displayBands.forEach { metric ->
                            OemDualSpeedBandRow(metric = metric, maxVal = maxVal, palette = palette)
                        }
                    }
                }
            }

            OemCardFooterStrip(
                palette = palette,
                leftText = "แท่งยาว = วิ่งได้ไกลกว่าด้วยแบต 1% เท่ากัน",
                showHomeButton = true,
                onGoHome = onGoHome,
                showNextButton = true,
                nextLabel = "ปัดดูต่อ",
                onNext = onNextPage
            )
        }
    }
}

@Composable
private fun LegendSwatch(color: Color, label: String, palette: EvDashPalette) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun OemDualSpeedBandRow(
    metric: EvSpeedBandEfficiency,
    maxVal: Double,
    palette: EvDashPalette
) {
    val v7 = metric.kmPerPercent7d
    val v30 = metric.kmPerPercent30d
    val deltaPct = if (v7 != null && v30 != null && v30 > 0.05) {
        (((v7 - v30) / v30) * 100.0).roundToInt()
    } else null

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = metric.band.label,
            modifier = Modifier.width(42.dp),
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val w7 = if (v7 != null) (v7 / maxVal).toFloat().coerceIn(0.08f, 1f) else 0f
            val w30 = if (v30 != null) (v30 / maxVal).toFloat().coerceIn(0.08f, 1f) else 0f

            // Top bar: 7-day Cobalt Blue
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.trackBg.copy(alpha = 0.55f))
            ) {
                if (w7 > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(w7)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(Brush.horizontalGradient(listOf(palette.blue, palette.blueDark)))
                    )
                }
            }
            // Bottom bar: 30-day Warm Gold
            if (w30 > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(w30)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.horizontalGradient(listOf(palette.gold, palette.goldDark)))
                )
            }
        }
        Column(
            modifier = Modifier.width(38.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = v7?.let { "%.2f".format(it) } ?: "—",
                style = MaterialTheme.typography.labelSmall,
                color = if (v7 != null) palette.textPrimary else palette.textMuted,
                fontWeight = FontWeight.Bold,
                lineHeight = 13.sp
            )
            if (v30 != null) {
                Text(
                    text = "%.2f".format(v30),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    lineHeight = 11.sp
                )
            }
        }
        if (deltaPct != null) {
            val good = deltaPct >= 0
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (good) palette.emeraldSoft else palette.gold.copy(alpha = 0.16f))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${if (good) "+" else ""}$deltaPct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (good) palette.emerald else palette.gold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp
                )
            }
        } else {
            Spacer(Modifier.width(38.dp))
        }
    }
}

@Composable
private fun EfficiencyHighlightSideCard(
    summary: EvDashboardSummary,
    palette: EvDashPalette,
    modifier: Modifier = Modifier
) {
    val delta = summary.efficiencyDeltaPercent
    val positive = (delta ?: 0.0) >= 0.0

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceSoft)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "เทียบที่ความเร็วเท่ากัน",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Text(
            text = "7 วันล่าสุด เทียบ 30 วันก่อนหน้า",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        if (delta != null) {
            Text(
                text = "${if (positive) "+" else ""}${"%.1f".format(delta)}%",
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (positive) palette.emerald else palette.gold
            )
            Text(
                text = if (positive) {
                    "สัปดาห์นี้ประหยัดกว่า ${abs(delta).roundToInt()}% ที่ความเร็วเดียวกัน"
                } else {
                    "สัปดาห์นี้ใช้ไฟมากกว่า ${abs(delta).roundToInt()}% เล็กน้อย"
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = "%.2f".format(summary.kmPerPercent7d),
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.emerald
            )
            Text(
                text = "กม. ต่อแบต 1% (ค่าเฉลี่ยปัจจุบัน)",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "ช่วยดูพฤติกรรมกินไฟจริงตามความเร็วและสภาพอากาศ โดยระบบจะเรียนรู้อัตโนมัติทุกทริป",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp
        )
    }
}

// =========================================================================
// PAGE 2: Today Distance Ring + Today Cost + 7-Day Distance Bar Chart
// =========================================================================

@Composable
private fun Page2TodayRingAnd7dChartCard(
    summary: EvDashboardSummary,
    palette: EvDashPalette,
    isWide: Boolean,
    onGoHome: () -> Unit,
    onNextPage: () -> Unit
) {
    val latestChargeText = summary.latestCharge?.let { ch ->
        " • ชาร์จล่าสุด ${ch.startSocPercent}%→${ch.endSocPercent}% (${"%.0f".format(ch.costBaht)} ฿)"
    }.orEmpty()

    OemPageCard(palette = palette) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TodayDistanceRingSection(
                            summary = summary,
                            palette = palette,
                            modifier = Modifier.weight(0.95f)
                        )
                        TodayCostAnd7dBarsSection(
                            summary = summary,
                            palette = palette,
                            modifier = Modifier.weight(1.35f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TodayDistanceRingSection(
                            summary = summary,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TodayCostAnd7dBarsSection(
                            summary = summary,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            OemCardFooterStrip(
                palette = palette,
                leftText = "ขับไป ${summary.drivingDaysIn7d} วันใน 7 วันนี้ • รวม ${"%.1f".format(summary.totalDistance7dKm)} กม.$latestChargeText",
                showHomeButton = true,
                onGoHome = onGoHome,
                showNextButton = true,
                nextLabel = "ปัดดูต่อ",
                onNext = onNextPage
            )
        }
    }
}

@Composable
private fun TodayDistanceRingSection(
    summary: EvDashboardSummary,
    palette: EvDashPalette,
    modifier: Modifier = Modifier
) {
    val progress = (summary.todaySocUsedPercent / 100f).coerceIn(0.06f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(154.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 10.dp.toPx()
                drawArc(
                    color = palette.trackBg,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeW)
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(palette.blue, palette.emerald, palette.blue)),
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Left % badge pill on ring rim
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.card)
                    .border(2.dp, palette.blue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${summary.todaySocUsedPercent}%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.blue
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ขับวันนี้", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                Text(
                    text = "%.1f".format(summary.todayDistanceKm),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    lineHeight = 34.sp
                )
                Text("กิโลเมตร", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceSoft)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${"%.2f".format(summary.kmPerPercent7d)} กม./%",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.emerald
                    )
                }
            }
        }

        // Warm amber pill below ring (identical to screenshot!)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.horizontalGradient(listOf(palette.gold, palette.goldDark)))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = "ใช้แบตไป ${summary.todaySocUsedPercent}% • เหลือ ${summary.range.currentSocPercent}% • สำรอง ${summary.range.reservePercent}%",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TodayCostAnd7dBarsSection(
    summary: EvDashboardSummary,
    palette: EvDashPalette,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OemKpiSmallCard(
                label = "ค่าไฟวันนี้",
                value = "${"%.1f".format(summary.todayCostBaht)} บาท",
                valueColor = palette.gold,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
            OemKpiSmallCard(
                label = "ค่าไฟต่อ กม.",
                value = "${"%.2f".format(summary.avgCostPerKmBaht)} ฿/กม.",
                valueColor = palette.emerald,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceSoft)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "7 วันล่าสุด (กม.)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = "รวม ${"%.1f".format(summary.totalDistance7dKm)} กม.",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.blue
                )
            }
            Spacer(Modifier.height(10.dp))
            OemSevenDayBarChart(points = summary.daily7dPoints, palette = palette)
        }
    }
}

@Composable
private fun OemKpiSmallCard(
    label: String,
    value: String,
    valueColor: Color,
    palette: EvDashPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceSoft)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OemSevenDayBarChart(
    points: List<EvDailyDistancePoint>,
    palette: EvDashPalette
) {
    val maxKm = (points.maxOfOrNull { it.distanceKm } ?: 0.0).coerceAtLeast(10.0)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEach { pt ->
            val ratio = (pt.distanceKm / maxKm).toFloat().coerceIn(0.08f, 1f)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (pt.distanceKm >= 0.5) "${pt.distanceKm.roundToInt()}" else "0",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (pt.isToday) palette.emerald else palette.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height((62f * ratio).dp)
                        .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(
                            when {
                                pt.isToday -> Brush.verticalGradient(listOf(palette.emerald, Color(0xFF0D9488)))
                                pt.distanceKm > 0.0 -> Brush.verticalGradient(listOf(palette.blue, palette.blueDark))
                                else -> Brush.verticalGradient(listOf(palette.trackBg, palette.trackBg))
                            }
                        )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (pt.isToday) "วันนี้" else pt.dayLabel,
                    fontSize = 10.sp,
                    fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (pt.isToday) palette.textPrimary else palette.textMuted
                )
            }
        }
    }
}

// =========================================================================
// PAGE 3: Daily km/% Line Trend Chart + Speed/Time + Compact Charge Estimator
// =========================================================================

@Composable
private fun Page3DailyTrendAndChargeCard(
    profile: EvVehicleProfile,
    summary: EvDashboardSummary,
    palette: EvDashPalette,
    isWide: Boolean,
    chargerPowerKw: Double,
    targetSoc: Int,
    onSelectPowerKw: (Double) -> Unit,
    onSelectTargetSoc: (Int) -> Unit,
    onLogCharge: () -> Unit,
    onGoHome: () -> Unit,
    onNextPage: () -> Unit
) {
    OemPageCard(palette = palette) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        DailyEfficiencyLineSection(
                            summary = summary,
                            palette = palette,
                            modifier = Modifier.weight(1.1f)
                        )
                        SpeedAndChargeEstimatorSection(
                            profile = profile,
                            summary = summary,
                            palette = palette,
                            chargerPowerKw = chargerPowerKw,
                            targetSoc = targetSoc,
                            onSelectPowerKw = onSelectPowerKw,
                            onSelectTargetSoc = onSelectTargetSoc,
                            onLogCharge = onLogCharge,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DailyEfficiencyLineSection(
                            summary = summary,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SpeedAndChargeEstimatorSection(
                            profile = profile,
                            summary = summary,
                            palette = palette,
                            chargerPowerKw = chargerPowerKw,
                            targetSoc = targetSoc,
                            onSelectPowerKw = onSelectPowerKw,
                            onSelectTargetSoc = onSelectTargetSoc,
                            onLogCharge = onLogCharge,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            OemCardFooterStrip(
                palette = palette,
                leftText = "ขับความเร็วคงที่ 50–75 กม./ชม. ช่วยให้ได้ระยะต่อแบต 1% สูงสุด",
                showHomeButton = true,
                onGoHome = onGoHome,
                showNextButton = true,
                nextLabel = "ปัดดูต่อ",
                onNext = onNextPage
            )
        }
    }
}

@Composable
private fun DailyEfficiencyLineSection(
    summary: EvDashboardSummary,
    palette: EvDashPalette,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ระยะต่อแบต 1% (7 วัน)", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "%.2f".format(summary.kmPerPercent7d),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.emerald,
                        lineHeight = 38.sp
                    )
                    Text(
                        text = "กม./%",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Text(
                    text = "ค่าเฉลี่ย 30 วัน: ${"%.2f".format(summary.kmPerPercent30d)} กม./%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }

            // Circular usable range pill badge (just like screenshot's "คาดว่าวิ่งได้ 231 กม."!)
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceSoft)
                    .border(2.dp, palette.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("วิ่งได้จริง", fontSize = 9.sp, color = palette.textMuted)
                    Text(
                        text = "${summary.range.usableRangeKm}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        lineHeight = 22.sp
                    )
                    Text("กม.", fontSize = 9.sp, color = palette.emerald, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceSoft)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "กม. ต่อแบต 1% • เทรนด์ 7 วัน",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = "- - เฉลี่ย ${"%.2f".format(summary.kmPerPercent30d)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
            Spacer(Modifier.height(8.dp))
            SevenDayEfficiencyLineChart(
                points = summary.daily7dPoints,
                avg30d = summary.kmPerPercent30d,
                palette = palette
            )
        }
    }
}

@Composable
private fun SevenDayEfficiencyLineChart(
    points: List<EvDailyDistancePoint>,
    avg30d: Double,
    palette: EvDashPalette
) {
    val values = points.map { it.kmPerPercent ?: avg30d }
    val minVal = ((values + avg30d).minOrNull() ?: 2.0).coerceAtLeast(0.5) - 0.5
    val maxVal = ((values + avg30d).maxOrNull() ?: 5.0) + 0.5
    val span = (maxVal - minVal).coerceAtLeast(1.0)

    Column(modifier = Modifier.fillMaxWidth()) {
        // Value labels row above points
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            points.forEach { pt ->
                val v = pt.kmPerPercent
                Text(
                    text = v?.let { "%.1f".format(it) } ?: "·",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    fontWeight = if (v != null) FontWeight.Bold else FontWeight.Normal,
                    color = if (v != null && v >= avg30d) palette.emerald else palette.textMuted
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .padding(horizontal = 10.dp)
        ) {
            val w = size.width
            val h = size.height
            val padY = 8.dp.toPx()
            val usableH = (h - padY * 2).coerceAtLeast(10f)

            fun yFor(v: Double): Float {
                val norm = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
                return padY + (1f - norm) * usableH
            }

            // Horizontal dashed 30-day average reference line
            val avgY = yFor(avg30d)
            drawLine(
                color = palette.textMuted.copy(alpha = 0.5f),
                start = Offset(0f, avgY),
                end = Offset(w, avgY),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            if (points.isNotEmpty()) {
                val stepX = if (points.size > 1) w / (points.size - 1) else 0f
                val coords = points.mapIndexed { idx, pt ->
                    val x = idx * stepX
                    val v = pt.kmPerPercent ?: avg30d
                    Triple(x, yFor(v), pt.kmPerPercent != null)
                }

                // Soft area fill
                val fillPath = Path().apply {
                    moveTo(coords.first().first, h)
                    coords.forEach { (x, y, _) -> lineTo(x, y) }
                    lineTo(coords.last().first, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(palette.emerald.copy(alpha = 0.22f), Color.Transparent)
                    )
                )

                // Crisp emerald line
                val linePath = Path().apply {
                    coords.forEachIndexed { idx, (x, y, _) ->
                        if (idx == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = palette.emerald,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Nodes
                coords.forEach { (x, y, isActual) ->
                    val dotColor = if (isActual) palette.emerald else palette.textMuted
                    drawCircle(color = palette.card, radius = 5.dp.toPx(), center = Offset(x, y))
                    drawCircle(color = dotColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            points.forEach { pt ->
                Text(
                    text = if (pt.isToday) "วันนี้" else pt.dayLabel,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (pt.isToday) palette.textPrimary else palette.textMuted
                )
            }
        }
    }
}

@Composable
private fun SpeedAndChargeEstimatorSection(
    profile: EvVehicleProfile,
    summary: EvDashboardSummary,
    palette: EvDashPalette,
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

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OemKpiSmallCard(
                label = "ความเร็วเฉลี่ยวันนี้",
                value = "${summary.todayAvgSpeedKmh.roundToInt()} กม./ชม.",
                valueColor = palette.blue,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
            OemKpiSmallCard(
                label = "เวลาขับวันนี้",
                value = CinemaTimeFormat.formatTimestamp(summary.todayDurationSeconds),
                valueColor = palette.textPrimary,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
        }

        // Compact Charge Time & Cost Calculator Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceSoft)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = palette.gold, modifier = Modifier.size(16.dp))
                    Text(
                        text = "คำนวณชาร์จ EV",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = "${profile.currentSocPercent}% → $safeTarget%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.blue
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(7.0 to "7kW", 50.0 to "50kW", 80.0 to "80kW", 120.0 to "120kW").forEach { (kw, lbl) ->
                    OemMiniTogglePill(
                        label = lbl,
                        selected = chargerPowerKw == kw,
                        palette = palette,
                        onClick = { onSelectPowerKw(kw) }
                    )
                }
                Spacer(Modifier.width(4.dp))
                listOf(80, 90, 100).forEach { pct ->
                    OemMiniTogglePill(
                        label = "$pct%",
                        selected = targetSoc == pct,
                        palette = palette,
                        onClick = { onSelectTargetSoc(pct) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "⏱ ${estimate.estimatedMinutes} นาที • ${"%.1f".format(estimate.energyKwh)} kWh • ~${"%.0f".format(estimate.estimatedCostBaht)} ฿",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.emerald)
                        .clickable(onClick = onLogCharge)
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "จดชาร์จ",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun OemMiniTogglePill(
    label: String,
    selected: Boolean,
    palette: EvDashPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) palette.blue else palette.card)
            .border(1.dp, if (selected) palette.blue else palette.border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else palette.textSecondary
        )
    }
}

// =========================================================================
// PAGE 4: Eco Driving Score Ring + Speed Zone Share Breakdown + History
// =========================================================================

@Composable
private fun Page4EcoScoreAndSpeedShareCard(
    summary: EvDashboardSummary,
    tripCount: Int,
    chargeCount: Int,
    palette: EvDashPalette,
    isWide: Boolean,
    onOpenHistory: () -> Unit,
    onGoHome: () -> Unit,
    onNextPage: () -> Unit
) {
    OemPageCard(palette = palette) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        EcoScoreLeftPanel(
                            summary = summary,
                            palette = palette,
                            modifier = Modifier.weight(1.05f)
                        )
                        SpeedZoneShareRightPanel(
                            summary = summary,
                            tripCount = tripCount,
                            chargeCount = chargeCount,
                            palette = palette,
                            onOpenHistory = onOpenHistory,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EcoScoreLeftPanel(
                            summary = summary,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SpeedZoneShareRightPanel(
                            summary = summary,
                            tripCount = tripCount,
                            chargeCount = chargeCount,
                            palette = palette,
                            onOpenHistory = onOpenHistory,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            OemCardFooterStrip(
                palette = palette,
                leftText = "${summary.ecoGradeLabel} • เบรกแรง ${summary.totalHardBrakes7d} ครั้ง • เร่งแรง ${summary.totalHardAccels7d} ครั้ง (7 วัน)",
                showHomeButton = true,
                onGoHome = onGoHome,
                showNextButton = true,
                nextLabel = "วางแผนทริป",
                onNext = onNextPage
            )
        }
    }
}

// =========================================================================
// PAGE 5: Out-of-Province EV Trip Range & Cost Planner (OEM Frost-Pearl)
// =========================================================================

@Composable
private fun Page5EvTripPlannerCard(
    profile: EvVehicleProfile,
    trips: List<EvTripRecord>,
    palette: EvDashPalette,
    isWide: Boolean,
    onOpenMapsUrl: (url: String, title: String) -> Unit,
    onGoHome: () -> Unit
) {
    var destinationName by remember { mutableStateOf("พัทยา") }
    var oneWayKm by remember { mutableDoubleStateOf(150.0) }
    var roundTrip by remember { mutableStateOf(true) }
    var useFullBatteryStart by remember { mutableStateOf(false) }
    var customStartSoc by remember(profile.currentSocPercent) { mutableIntStateOf(profile.currentSocPercent) }
    var speedProfile by remember { mutableStateOf(EvTripSpeedProfile.HIGHWAY) }
    var chargerPowerKw by remember { mutableDoubleStateOf(80.0) }
    var usePublicDcRate by remember { mutableStateOf(true) }
    var showCustomRouteDialog by remember { mutableStateOf(false) }

    val startSoc = if (useFullBatteryStart) 100 else customStartSoc
    val chargerRate = if (usePublicDcRate) 7.5 else profile.electricityRateBahtPerKwh

    val plan = remember(
        profile,
        trips,
        destinationName,
        oneWayKm,
        roundTrip,
        startSoc,
        speedProfile,
        chargerPowerKw,
        chargerRate
    ) {
        EvAnalyticsEngine.planTrip(
            profile = profile,
            trips = trips,
            input = EvTripPlanInput(
                destinationName = destinationName,
                oneWayDistanceKm = oneWayKm,
                roundTrip = roundTrip,
                startSocPercent = startSoc,
                reservePercent = profile.reservePercent,
                speedProfile = speedProfile,
                chargerPowerKw = chargerPowerKw,
                publicChargerRateBahtPerKwh = chargerRate,
                chargeStopTargetSoc = 80
            )
        )
    }

    if (showCustomRouteDialog) {
        CustomTripRouteDialog(
            initialDest = destinationName,
            initialKm = oneWayKm,
            onDismiss = { showCustomRouteDialog = false },
            onConfirm = { name, km ->
                destinationName = name.trim().ifBlank { "ทริปของฉัน" }
                oneWayKm = km.coerceIn(5.0, 2500.0)
                showCustomRouteDialog = false
            }
        )
    }

    OemPageCard(palette = palette) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        TripPlannerControlsColumn(
                            profile = profile,
                            destinationName = destinationName,
                            oneWayKm = oneWayKm,
                            roundTrip = roundTrip,
                            startSoc = startSoc,
                            useFullBatteryStart = useFullBatteryStart,
                            speedProfile = speedProfile,
                            chargerPowerKw = chargerPowerKw,
                            usePublicDcRate = usePublicDcRate,
                            palette = palette,
                            onSelectPreset = { preset ->
                                destinationName = preset.name
                                oneWayKm = preset.oneWayKm
                            },
                            onOpenCustomRoute = { showCustomRouteDialog = true },
                            onAdjustKm = { delta -> oneWayKm = (oneWayKm + delta).coerceIn(10.0, 2500.0) },
                            onSetRoundTrip = { roundTrip = it },
                            onSetUseFullStart = { useFull ->
                                useFullBatteryStart = useFull
                                if (!useFull) customStartSoc = profile.currentSocPercent
                            },
                            onAdjustStartSoc = { delta ->
                                useFullBatteryStart = false
                                customStartSoc = (customStartSoc + delta).coerceIn(10, 100)
                            },
                            onSelectSpeedProfile = { speedProfile = it },
                            onSelectChargerPower = { chargerPowerKw = it },
                            onSetUsePublicRate = { usePublicDcRate = it },
                            modifier = Modifier.weight(1.05f)
                        )
                        TripPlannerResultColumn(
                            plan = plan,
                            palette = palette,
                            onOpenEvChargers = {
                                onOpenMapsUrl(
                                    EvAnalyticsEngine.buildEvChargersMapsUrl(plan.destinationName),
                                    "ตู้ชาร์จ EV ${plan.destinationName}"
                                )
                            },
                            onOpenDirections = {
                                onOpenMapsUrl(
                                    EvAnalyticsEngine.buildRouteDirectionsMapsUrl(plan.destinationName),
                                    "นำทางไป ${plan.destinationName}"
                                )
                            },
                            modifier = Modifier.weight(1.15f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TripPlannerControlsColumn(
                            profile = profile,
                            destinationName = destinationName,
                            oneWayKm = oneWayKm,
                            roundTrip = roundTrip,
                            startSoc = startSoc,
                            useFullBatteryStart = useFullBatteryStart,
                            speedProfile = speedProfile,
                            chargerPowerKw = chargerPowerKw,
                            usePublicDcRate = usePublicDcRate,
                            palette = palette,
                            onSelectPreset = { preset ->
                                destinationName = preset.name
                                oneWayKm = preset.oneWayKm
                            },
                            onOpenCustomRoute = { showCustomRouteDialog = true },
                            onAdjustKm = { delta -> oneWayKm = (oneWayKm + delta).coerceIn(10.0, 2500.0) },
                            onSetRoundTrip = { roundTrip = it },
                            onSetUseFullStart = { useFull ->
                                useFullBatteryStart = useFull
                                if (!useFull) customStartSoc = profile.currentSocPercent
                            },
                            onAdjustStartSoc = { delta ->
                                useFullBatteryStart = false
                                customStartSoc = (customStartSoc + delta).coerceIn(10, 100)
                            },
                            onSelectSpeedProfile = { speedProfile = it },
                            onSelectChargerPower = { chargerPowerKw = it },
                            onSetUsePublicRate = { usePublicDcRate = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        TripPlannerResultColumn(
                            plan = plan,
                            palette = palette,
                            onOpenEvChargers = {
                                onOpenMapsUrl(
                                    EvAnalyticsEngine.buildEvChargersMapsUrl(plan.destinationName),
                                    "ตู้ชาร์จ EV ${plan.destinationName}"
                                )
                            },
                            onOpenDirections = {
                                onOpenMapsUrl(
                                    EvAnalyticsEngine.buildRouteDirectionsMapsUrl(plan.destinationName),
                                    "นำทางไป ${plan.destinationName}"
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            OemCardFooterStrip(
                palette = palette,
                leftText = "คำนวณจาก ${"%.2f".format(plan.effectiveKmPerPercent)} กม./1% (${if (plan.isUsingLearnedData) "พฤติกรรมจริง 30 วัน" else "ค่าเริ่มต้นรถ"}) • สำรอง ${plan.reservePercent}%",
                showHomeButton = true,
                onGoHome = onGoHome,
                showNextButton = true,
                nextLabel = "กลับหน้าแรก",
                onNext = onGoHome
            )
        }
    }
}

@Composable
private fun TripPlannerControlsColumn(
    profile: EvVehicleProfile,
    destinationName: String,
    oneWayKm: Double,
    roundTrip: Boolean,
    startSoc: Int,
    useFullBatteryStart: Boolean,
    speedProfile: EvTripSpeedProfile,
    chargerPowerKw: Double,
    usePublicDcRate: Boolean,
    palette: EvDashPalette,
    onSelectPreset: (com.j5play.m3u.ev.EvRoutePreset) -> Unit,
    onOpenCustomRoute: () -> Unit,
    onAdjustKm: (Double) -> Unit,
    onSetRoundTrip: (Boolean) -> Unit,
    onSetUseFullStart: (Boolean) -> Unit,
    onAdjustStartSoc: (Int) -> Unit,
    onSelectSpeedProfile: (EvTripSpeedProfile) -> Unit,
    onSelectChargerPower: (Double) -> Unit,
    onSetUsePublicRate: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Route, contentDescription = null, tint = palette.blue, modifier = Modifier.size(18.dp))
                Text(
                    text = "วางแผนทริป EV ต่างจังหวัด",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
            OemMiniTogglePill(
                label = "กรอกเอง",
                selected = false,
                palette = palette,
                onClick = onOpenCustomRoute
            )
        }

        // Popular Thai highway destinations
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            EvAnalyticsEngine.thaiRoutePresets.forEach { preset ->
                val isSelected = destinationName == preset.name && abs(oneWayKm - preset.oneWayKm) < 1.0
                OemMiniTogglePill(
                    label = "${preset.name} (${preset.oneWayKm.roundToInt()})",
                    selected = isSelected,
                    palette = palette,
                    onClick = { onSelectPreset(preset) }
                )
            }
        }

        // Distance Stepper + Round-Trip / One-Way Toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceSoft)
                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ระยะทางขาไป ($destinationName)",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OemMiniTogglePill("ไป-กลับ", roundTrip, palette) { onSetRoundTrip(true) }
                    OemMiniTogglePill("เที่ยวเดียว", !roundTrip, palette) { onSetRoundTrip(false) }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                OemMiniTogglePill("-50", false, palette) { onAdjustKm(-50.0) }
                OemMiniTogglePill("-10", false, palette) { onAdjustKm(-10.0) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenCustomRoute)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${oneWayKm.roundToInt()} กม." + if (roundTrip) " (รวม ${(oneWayKm * 2).roundToInt()})" else "",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.blue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OemMiniTogglePill("+10", false, palette) { onAdjustKm(+10.0) }
                OemMiniTogglePill("+50", false, palette) { onAdjustKm(+50.0) }
            }
        }

        // Start Battery % + Speed Profile + Charger Power
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceSoft)
                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("แบตออก:", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                OemMiniTogglePill(
                    label = "ตอนนี้ ${profile.currentSocPercent}%",
                    selected = !useFullBatteryStart && startSoc == profile.currentSocPercent,
                    palette = palette,
                    onClick = { onSetUseFullStart(false) }
                )
                OemMiniTogglePill(
                    label = "เต็ม 100%",
                    selected = useFullBatteryStart || startSoc == 100,
                    palette = palette,
                    onClick = { onSetUseFullStart(true) }
                )
                OemMiniTogglePill("-5%", false, palette) { onAdjustStartSoc(-5) }
                OemMiniTogglePill("+5%", false, palette) { onAdjustStartSoc(+5) }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("ความเร็ว:", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                EvTripSpeedProfile.entries.forEach { sp ->
                    OemMiniTogglePill(
                        label = "${sp.label} ${sp.speedRangeLabel}",
                        selected = speedProfile == sp,
                        palette = palette,
                        onClick = { onSelectSpeedProfile(sp) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("ตู้ชาร์จ:", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                listOf(50.0 to "50kW", 80.0 to "80kW", 120.0 to "120kW").forEach { (kw, lbl) ->
                    OemMiniTogglePill(lbl, chargerPowerKw == kw, palette) { onSelectChargerPower(kw) }
                }
                OemMiniTogglePill(
                    label = if (usePublicDcRate) "DC 7.5฿" else "บ้าน ${"%.1f".format(profile.electricityRateBahtPerKwh)}฿",
                    selected = usePublicDcRate,
                    palette = palette,
                    onClick = { onSetUsePublicRate(!usePublicDcRate) }
                )
            }
        }
    }
}

@Composable
private fun TripPlannerResultColumn(
    plan: EvTripPlanResult,
    palette: EvDashPalette,
    onOpenEvChargers: () -> Unit,
    onOpenDirections: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noChargeNeeded = plan.canCompleteWithoutCharge
    val bannerColor = if (noChargeNeeded) palette.emeraldSoft else palette.gold.copy(alpha = 0.14f)
    val bannerBorder = if (noChargeNeeded) palette.emerald.copy(alpha = 0.45f) else palette.gold.copy(alpha = 0.45f)
    val bannerAccent = if (noChargeNeeded) palette.emerald else palette.gold

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1. Hero Feasibility Verdict Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .background(bannerColor)
                .border(1.dp, bannerBorder, RoundedCornerShape(15.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (noChargeNeeded) {
                        if (plan.roundTrip) "✓ ไป-กลับได้สบาย ไม่ต้องแวะชาร์จ" else "✓ วิ่งถึงปลายทางได้ ไม่ต้องแวะชาร์จ"
                    } else {
                        "⚡ แนะนำแวะชาร์จ ${plan.chargeStops.size} ครั้ง (+${plan.totalChargeMinutes} นาที)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = bannerAccent,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${plan.totalDistanceKm.roundToInt()} กม.",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
            }

            // 3-node Battery Journey Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                JourneySocNode(
                    label = "ออกเดินทาง",
                    socText = "${plan.startSocPercent}%",
                    tint = palette.blue,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                Text("→", color = palette.textMuted, fontWeight = FontWeight.Bold)
                val destSoc = if (plan.canReachOneWayWithoutCharge) plan.rawArrivalOneWaySocPercent else plan.simulatedArrivalOneWaySocPercent
                JourneySocNode(
                    label = "ถึง${plan.destinationName}",
                    socText = "$destSoc%",
                    tint = if (plan.canReachOneWayWithoutCharge) palette.emerald else palette.gold,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                if (plan.roundTrip) {
                    Text("→", color = palette.textMuted, fontWeight = FontWeight.Bold)
                    val finalSoc = if (noChargeNeeded) plan.rawArrivalFinalSocPercent else plan.simulatedFinalSocPercent
                    JourneySocNode(
                        label = "กลับถึงบ้าน",
                        socText = "$finalSoc%",
                        tint = if (finalSoc >= plan.reservePercent) palette.emerald else palette.rose,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. Cost / Duration / Savings KPI Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            OemKpiSmallCard(
                label = "ค่าไฟทั้งทริป",
                value = "~${plan.totalElectricityCostBaht.roundToInt()} ฿",
                valueColor = palette.gold,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
            OemKpiSmallCard(
                label = "ขับ+ชาร์จ",
                value = formatHoursMinutes(plan.estimatedDrivingMinutes + plan.totalChargeMinutes),
                valueColor = palette.blue,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
            OemKpiSmallCard(
                label = "ประหยัดน้ำมัน",
                value = "~${plan.estimatedSavingsVsGasBaht.roundToInt()} ฿",
                valueColor = palette.emerald,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. Planned Charge Stops Breakdown (when stops > 0)
        if (plan.chargeStops.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceSoft)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "แผนจุดแวะชาร์จ (เหลือแบตสำรอง ${plan.reservePercent}% ทุกช่วง)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                plan.chargeStops.take(4).forEach { stop ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "จุดที่ ${stop.stopNumber} (${stop.legLabel} • กม.ที่ ${stop.atDistanceKm})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ชาร์จ ${stop.arrivalSocPercent}% → ${stop.chargeToSocPercent}% (${"%.1f".format(stop.energyKwh)} kWh)",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "~${stop.estimatedMinutes} นาที",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.emerald
                            )
                            Text(
                                text = "~${stop.estimatedCostBaht.roundToInt()} ฿",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.gold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (plan.chargeStops.size > 4) {
                    Text(
                        text = "+ อีก ${plan.chargeStops.size - 4} จุดชาร์จ (รวมชาร์จ ${plan.totalChargeMinutes} นาที)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }

        // 4. 1-Tap Google Maps EV Chargers & Directions Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.emerald)
                    .clickable(onClick = onOpenEvChargers)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.EvStation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "หาตู้ชาร์จ${plan.destinationName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.blue)
                    .clickable(onClick = onOpenDirections)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "เปิดเส้นทาง Maps",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun JourneySocNode(
    label: String,
    socText: String,
    tint: Color,
    palette: EvDashPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = socText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = tint
        )
    }
}

private fun formatHoursMinutes(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h <= 0 -> "$m น."
        m == 0 -> "$h ชม."
        else -> "$h ชม. $m น."
    }
}

@Composable
private fun CustomTripRouteDialog(
    initialDest: String,
    initialKm: Double,
    onDismiss: () -> Unit,
    onConfirm: (destinationName: String, oneWayKm: Double) -> Unit
) {
    var name by remember(initialDest) { mutableStateOf(initialDest) }
    var kmText by remember(initialKm) { mutableStateOf(initialKm.roundToInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("กำหนดปลายทางและระยะทาง") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("ชื่อปลายทาง (เช่น บางแสน, ชะอำ, น่าน)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = kmText,
                    onValueChange = { kmText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("ระยะทางขาไป (กิโลเมตร)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedKm = kmText.toDoubleOrNull() ?: initialKm
                    onConfirm(name, parsedKm)
                }
            ) { Text("คำนวณทริป") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

@Composable
private fun EcoScoreLeftPanel(
    summary: EvDashboardSummary,
    palette: EvDashPalette,
    modifier: Modifier = Modifier
) {
    val scoreColor = when {
        summary.avgEcoScore >= 88 -> palette.emerald
        summary.avgEcoScore >= 72 -> palette.gold
        else -> palette.rose
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.Eco, contentDescription = null, tint = scoreColor, modifier = Modifier.size(18.dp))
                Text(
                    text = "การขับขี่ (Eco Score)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
            Text(
                text = summary.ecoGradeLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = scoreColor
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Circular Eco Gauge (matches screenshot's green "94 คะแนนรวม"!)
            Box(
                modifier = Modifier.size(88.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = palette.trackBg,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = scoreColor,
                        startAngle = -90f,
                        sweepAngle = (summary.avgEcoScore / 100f).coerceIn(0f, 1f) * 360f,
                        useCenter = false,
                        style = stroke
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${summary.avgEcoScore}",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scoreColor,
                        lineHeight = 27.sp
                    )
                    Text("คะแนนรวม", fontSize = 9.sp, color = palette.textMuted)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EcoStatBulletRow(palette.rose, "เบรกแรง (7 วัน)", "${summary.totalHardBrakes7d} ครั้ง", palette)
                EcoStatBulletRow(palette.gold, "เร่งแรง (7 วัน)", "${summary.totalHardAccels7d} ครั้ง", palette)
                EcoStatBulletRow(palette.blue, "ความเร็วสูงสุดวันนี้", "${summary.todayMaxSpeedKmh.roundToInt()} กม./ชม.", palette)
            }
        }

        // Bottom Today Summary 3-col Box (matches screenshot's "สรุปการขับ วันนี้: 35.3 | 0:57 | 38")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceSoft)
                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                text = "สรุปการขับ วันนี้",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TodayMiniTripleStat("%.1f".format(summary.todayDistanceKm), "กม.", palette)
                TodayMiniTripleStat(CinemaTimeFormat.formatTimestamp(summary.todayDurationSeconds), "เวลาขับ", palette)
                TodayMiniTripleStat("${summary.todayAvgSpeedKmh.roundToInt()}", "กม./ชม.", palette)
            }
        }
    }
}

@Composable
private fun EcoStatBulletRow(dotColor: Color, label: String, value: String, palette: EvDashPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
    }
}

@Composable
private fun TodayMiniTripleStat(value: String, unit: String, palette: EvDashPalette) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary
        )
        Text(text = unit, fontSize = 10.sp, color = palette.textMuted)
    }
}

@Composable
private fun SpeedZoneShareRightPanel(
    summary: EvDashboardSummary,
    tripCount: Int,
    chargeCount: Int,
    palette: EvDashPalette,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val zoneColors = listOf(
        Color(0xFF64748B),
        palette.blue,
        palette.emerald,
        palette.gold,
        palette.rose
    )
    val shares = summary.speedZoneShares
    val hasAnyShare = shares.any { it.sharePercent > 0 }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceSoft)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "สัดส่วนย่านความเร็ว (30 วัน)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            // Stacked horizontal bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.trackBg)
            ) {
                if (hasAnyShare) {
                    shares.forEachIndexed { idx, zone ->
                        if (zone.sharePercent > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(zone.sharePercent.toFloat())
                                    .fillMaxHeight()
                                    .background(zoneColors[idx % zoneColors.size])
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                shares.forEachIndexed { idx, zone ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(zoneColors[idx % zoneColors.size])
                            )
                            Text(
                                text = zone.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Text(
                            text = "${zone.sharePercent}% • ${zone.minutes} น.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        // Clean History Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceControl)
                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenHistory)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = palette.blue, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "ดูประวัติทริป ($tripCount) & การชาร์จ ($chargeCount)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }
    }
}

// =========================================================================
// SHARED OEM CARD FRAME & FOOTER STRIP
// =========================================================================

@Composable
private fun OemPageCard(
    palette: EvDashPalette,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, palette.border, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = palette.card,
        shadowElevation = if (palette.isLight) 2.dp else 0.dp
    ) {
        content()
    }
}

@Composable
private fun OemCardFooterStrip(
    palette: EvDashPalette,
    leftText: String,
    showHomeButton: Boolean,
    onGoHome: () -> Unit,
    showNextButton: Boolean,
    nextLabel: String,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceSoft)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = leftText,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showHomeButton) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onGoHome)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "หน้าแรก",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        if (showNextButton) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onNext)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = nextLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.blue,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.blue,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

// =========================================================================
// PERSISTENT OEM-STYLE BOTTOM CONTROL & MEDIA DOCK
// =========================================================================

@Composable
private fun OemBottomCockpitDock(
    profile: EvVehicleProfile,
    summary: EvDashboardSummary,
    liveTrip: LiveEvTripState,
    palette: EvDashPalette,
    currentPage: Int,
    totalHistoryCount: Int,
    onSelectPage: (Int) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartOrFinishGps: () -> Unit,
    onCancelGps: () -> Unit,
    onOpenManualTrip: () -> Unit,
    onOpenAddCharge: () -> Unit,
    onOpenTripPlanner: () -> Unit,
    onCycleReserve: () -> Unit,
    onOpenEvChargersMap: (() -> Unit)?,
    onOpenHistory: () -> Unit,
    onOpenQuickUrl: ((url: String, title: String, desktop: Boolean) -> Unit)?,
    onOpenM3uLibrary: (() -> Unit)?,
    onStartVoiceCommand: (() -> Unit)?,
    onOpenPassengerCast: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.border, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
        shadowElevation = if (palette.isLight) 2.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1. Status Header Strip + 5 Page Dots + Light/Dark & Settings pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${profile.vehicleName} • ${if (liveTrip.isTracking) "D ${liveTrip.currentSpeedKmh.roundToInt()} กม./ชม." else "P"} • ${"%.1f".format(summary.range.remainingKwh)} kWh",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Interactive Page Dots (6 pages)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    repeat(6) { idx ->
                        val active = idx == currentPage
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 18.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) palette.blue else palette.border)
                                .clickable { onSelectPage(idx) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.surfaceControl)
                            .clickable(onClick = onToggleTheme)
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(
                                imageVector = if (palette.isLight) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = "สลับโหมดสี",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (palette.isLight) "มืด" else "สว่าง",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.surfaceControl)
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Tune, contentDescription = "ตั้งค่ารถ", tint = palette.blue, modifier = Modifier.size(13.dp))
                            Text(
                                text = "ตั้งค่ารถ",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.blue
                            )
                        }
                    }
                }
            }

            // Live GPS active bar (appears only while actively recording a trip)
            if (liveTrip.isTracking) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.emeraldSoft)
                        .border(1.dp, palette.emerald.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (liveTrip.isBackgroundServiceActive) {
                            "● GPS เบื้องหลัง (ขับเกียร์ D ไม่หลุด): ${"%.2f".format(liveTrip.distanceKm)} กม. • ${liveTrip.currentSpeedKmh.roundToInt()} กม./ชม. • ${CinemaTimeFormat.formatTimestamp(liveTrip.durationSeconds)} • Eco ${liveTrip.liveEcoScore}"
                        } else {
                            "● GPS: ${"%.2f".format(liveTrip.distanceKm)} กม. • ${liveTrip.currentSpeedKmh.roundToInt()} กม./ชม. • ${CinemaTimeFormat.formatTimestamp(liveTrip.durationSeconds)} • Eco ${liveTrip.liveEcoScore}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.emerald,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ยกเลิก",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.rose,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onCancelGps)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // 2. Real EV Action Buttons Row (OEM tactile metallic pills)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OemDockActionButton(
                    icon = if (liveTrip.isTracking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    label = if (liveTrip.isTracking) "จบทริป (${"%.1f".format(liveTrip.distanceKm)} กม.)" else "จับทริป GPS",
                    accentColor = if (liveTrip.isTracking) palette.emerald else palette.blue,
                    emphasized = true,
                    palette = palette,
                    onClick = onStartOrFinishGps
                )
                OemDockActionButton(
                    icon = Icons.Rounded.Add,
                    label = "จดทริป",
                    accentColor = palette.textPrimary,
                    emphasized = false,
                    palette = palette,
                    onClick = onOpenManualTrip
                )
                OemDockActionButton(
                    icon = Icons.Rounded.BatteryChargingFull,
                    label = "จดชาร์จ",
                    accentColor = palette.emerald,
                    emphasized = false,
                    palette = palette,
                    onClick = onOpenAddCharge
                )
                OemDockActionButton(
                    icon = Icons.Rounded.Route,
                    label = "แผนทริป",
                    accentColor = palette.blue,
                    emphasized = currentPage == 5,
                    palette = palette,
                    onClick = onOpenTripPlanner
                )
                OemDockActionButton(
                    icon = Icons.Rounded.Bolt,
                    label = "สำรอง ${profile.reservePercent}%",
                    accentColor = palette.gold,
                    emphasized = false,
                    palette = palette,
                    onClick = onCycleReserve
                )
                if (onOpenEvChargersMap != null) {
                    OemDockActionButton(
                        icon = Icons.Rounded.EvStation,
                        label = "หาตู้ชาร์จ",
                        accentColor = palette.gold,
                        emphasized = false,
                        palette = palette,
                        onClick = onOpenEvChargersMap
                    )
                }
                OemDockActionButton(
                    icon = Icons.Rounded.History,
                    label = if (totalHistoryCount > 0) "ประวัติ ($totalHistoryCount)" else "ประวัติ",
                    accentColor = palette.textSecondary,
                    emphasized = false,
                    palette = palette,
                    onClick = onOpenHistory
                )
            }

            // 3. Bottom Quick Media / App Dock (matches the bottom app strip in screenshot!)
            val hasAnyMediaShortcut = onOpenQuickUrl != null ||
                onOpenM3uLibrary != null ||
                onStartVoiceCommand != null ||
                onOpenPassengerCast != null

            if (hasAnyMediaShortcut) {
                HorizontalDivider(color = palette.border.copy(alpha = 0.7f), thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onOpenQuickUrl != null) {
                        OemMediaDockPill(
                            icon = Icons.Rounded.PlayArrow,
                            label = "YouTube",
                            tint = Color(0xFFFF0033),
                            palette = palette,
                            onClick = { onOpenQuickUrl("https://m.youtube.com", "YouTube", false) }
                        )
                        OemMediaDockPill(
                            icon = Icons.Rounded.Movie,
                            label = "Viu",
                            tint = Color(0xFFD97706),
                            palette = palette,
                            onClick = { onOpenQuickUrl("https://www.viu.com", "Viu", false) }
                        )
                    }
                    if (onOpenM3uLibrary != null) {
                        OemMediaDockPill(
                            icon = Icons.Rounded.LiveTv,
                            label = "ทีวี M3U",
                            tint = palette.blue,
                            palette = palette,
                            onClick = onOpenM3uLibrary
                        )
                    }
                    if (onOpenQuickUrl != null) {
                        OemMediaDockPill(
                            icon = Icons.Rounded.Map,
                            label = "Maps",
                            tint = Color(0xFF16A34A),
                            palette = palette,
                            onClick = { onOpenQuickUrl("https://www.google.com/maps", "Google Maps", false) }
                        )
                    }
                    if (onStartVoiceCommand != null) {
                        OemMediaDockPill(
                            icon = Icons.Rounded.Mic,
                            label = "สั่งเสียง",
                            tint = Color(0xFF6366F1),
                            palette = palette,
                            onClick = onStartVoiceCommand
                        )
                    }
                    if (onOpenPassengerCast != null) {
                        OemMediaDockPill(
                            icon = Icons.Rounded.QrCode2,
                            label = "QR รีโมท",
                            tint = palette.emerald,
                            palette = palette,
                            onClick = onOpenPassengerCast
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OemDockActionButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    emphasized: Boolean,
    palette: EvDashPalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (emphasized) accentColor else palette.surfaceSoft)
            .border(
                width = 1.dp,
                color = if (emphasized) accentColor else palette.border,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (emphasized) Color.White else accentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (emphasized) Color.White else palette.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun OemMediaDockPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    palette: EvDashPalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceSoft)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1
        )
    }
}

// =========================================================================
// MODAL DIALOGS (History, Finish GPS Trip, Manual Trip, Charge Log, Settings)
// =========================================================================

@Composable
private fun EvHistoryListDialog(
    trips: List<EvTripRecord>,
    charges: List<EvChargeRecord>,
    onDeleteTrip: (String) -> Unit,
    onDeleteCharge: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showChargesTab by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("ประวัติทริป & การชาร์จ EV") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showChargesTab = false },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!showChargesTab) EvCyan else EvSurfaceElevated,
                            contentColor = if (!showChargesTab) Color.White else EvTextSecondary
                        )
                    ) {
                        Text("ทริป (${trips.size})", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { showChargesTab = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (showChargesTab) EvEmerald else EvSurfaceElevated,
                            contentColor = if (showChargesTab) Color.White else EvTextSecondary
                        )
                    ) {
                        Text("การชาร์จ (${charges.size})", fontWeight = FontWeight.Bold)
                    }
                }

                if (!showChargesTab) {
                    if (trips.isEmpty()) {
                        Text(
                            text = "ยังไม่มีประวัติทริป กด \"จับทริป GPS\" หรือ \"จดทริป\" เพื่อเริ่มบันทึก",
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(trips, key = { it.id }) { trip ->
                                val dateLabel = remember(trip.endedAtMillis) {
                                    SimpleDateFormat("d MMM HH:mm", Locale("th", "TH")).format(Date(trip.endedAtMillis))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EvSurfaceElevated)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = EvCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${"%.1f".format(trip.distanceKm)} กม. • ${trip.startSocPercent}%→${trip.endSocPercent}% (-${trip.socUsedPercent}%)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EvTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$dateLabel • ${trip.avgSpeedKmh.roundToInt()} กม./ชม. • Eco ${trip.ecoScore} • ~${"%.0f".format(trip.costBaht)} ฿",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EvTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteTrip(trip.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (charges.isEmpty()) {
                        Text(
                            text = "ยังไม่มีประวัติการชาร์จ กด \"จดชาร์จ\" เพื่อบันทึกค่าไฟจริง",
                            style = MaterialTheme.typography.bodySmall,
                            color = EvTextSecondary
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(charges, key = { it.id }) { ch ->
                                val dateLabel = remember(ch.timestampMillis) {
                                    SimpleDateFormat("d MMM HH:mm", Locale("th", "TH")).format(Date(ch.timestampMillis))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EvSurfaceElevated)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.EvStation, contentDescription = null, tint = EvEmerald, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${ch.stationName} (${ch.startSocPercent}%→${ch.endSocPercent}%)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EvTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$dateLabel • ${"%.1f".format(ch.energyKwh)} kWh • ${"%.0f".format(ch.costBaht)} ฿",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EvTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteCharge(ch.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "ลบ", tint = EvTextMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("ปิด") }
        }
    )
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
