package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AthleteProfile
import com.example.data.RunSession
import com.example.location.GpsCoordinate
import com.example.location.GpsMileTracker
import com.example.ui.DataUiState
import com.example.ui.LiveRunUiState
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EnergyCoral
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VoltLime

@Composable
fun MileTrackerScreen(
    profile: AthleteProfile,
    liveRunState: LiveRunUiState,
    runsState: DataUiState<List<RunSession>>,
    analyzingRunId: String?,
    onStartLiveRun: (GpsMileTracker) -> Unit,
    onPauseLiveRun: () -> Unit,
    onResumeLiveRun: (GpsMileTracker) -> Unit,
    onFinishAndSaveLiveRun: (String, String?) -> Unit,
    onDiscardLiveRun: () -> Unit,
    onSaveManualRun: (String, Double, Int, Int, String?) -> Unit,
    onAnalyzeRun: (RunSession) -> Unit,
    onDeleteRun: (String) -> Unit
) {
    val context = LocalContext.current
    val gpsTracker = remember(context) { GpsMileTracker(context) }

    var showPermissionDeniedBanner by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            showPermissionDeniedBanner = false
            onStartLiveRun(gpsTracker)
        } else {
            showPermissionDeniedBanner = true
        }
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    val runs = (runsState as? DataUiState.Success)?.data.orEmpty()
    val totalMiles = runs.sumOf { it.distanceMiles }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                LiveMileTrackerCard(
                    liveRunState = liveRunState,
                    weeklyGoal = profile.weeklyMileGoal,
                    totalMiles = totalMiles,
                    showPermissionDeniedBanner = showPermissionDeniedBanner,
                    onStartClick = {
                        if (hasLocationPermission()) {
                            showPermissionDeniedBanner = false
                            onStartLiveRun(gpsTracker)
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    onPauseClick = onPauseLiveRun,
                    onResumeClick = { onResumeLiveRun(gpsTracker) },
                    onFinishClick = { showFinishDialog = true },
                    onDiscardClick = onDiscardLiveRun,
                    onManualLogClick = { showManualDialog = true }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Mile Log & Split History",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${runs.size} runs • ${String.format("%.2f", totalMiles)} total miles",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { showManualDialog = true },
                        modifier = Modifier.testTag("log_manual_run_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log Run")
                    }
                }
            }

            when (runsState) {
                is DataUiState.Loading -> {
                    item {
                        Text(
                            text = "Syncing run history...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is DataUiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = runsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                is DataUiState.Success -> {
                    if (runs.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = "No miles tracked yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Start a live GPS run or log treadmill/track miles manually to unlock AI pacing feedback.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(runs, key = { it.id }) { run ->
                            RunHistoryCard(
                                run = run,
                                isAnalyzing = analyzingRunId == run.id,
                                onAnalyze = { onAnalyzeRun(run) },
                                onDelete = { onDeleteRun(run.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }

        if (showFinishDialog) {
            SaveLiveRunDialog(
                liveRunState = liveRunState,
                onDismiss = { showFinishDialog = false },
                onConfirm = { title, notes ->
                    showFinishDialog = false
                    onFinishAndSaveLiveRun(title, notes)
                }
            )
        }

        if (showManualDialog) {
            ManualRunDialog(
                onDismiss = { showManualDialog = false },
                onSave = { title, miles, mins, secs, notes ->
                    showManualDialog = false
                    onSaveManualRun(title, miles, mins, secs, notes)
                }
            )
        }
    }
}

@Composable
private fun LiveMileTrackerCard(
    liveRunState: LiveRunUiState,
    weeklyGoal: Double,
    totalMiles: Double,
    showPermissionDeniedBanner: Boolean,
    onStartClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onFinishClick: () -> Unit,
    onDiscardClick: () -> Unit,
    onManualLogClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(
            1.dp,
            if (liveRunState.isTracking) VoltLime.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.GpsFixed,
                        contentDescription = "GPS Mile Tracker",
                        tint = if (liveRunState.isTracking && !liveRunState.isPaused) VoltLime else ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (liveRunState.isTracking) {
                            if (liveRunState.isPaused) "RUN PAUSED" else "LIVE GPS TRACKING"
                        } else "MILE TRACKER",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (liveRunState.isTracking) VoltLime else ElectricCyan
                    )
                }
                val accuracyText = liveRunState.lastAccuracyMeters?.let { "±${it.toInt()}m" }
                    ?: "Goal ${weeklyGoal.toInt()} mi/wk"
                Surface(
                    color = ObsidianSurfaceElevated,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = accuracyText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Big Mile Readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = String.format("%.2f", liveRunState.distanceMiles),
                        style = MaterialTheme.typography.displayLarge,
                        color = VoltLime
                    )
                    Text(
                        text = "MILES THIS SESSION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatDuration(liveRunState.elapsedSeconds),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "ELAPSED TIME",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Metrics strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurfaceElevated)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCell(
                    label = "AVG PACE",
                    value = if (liveRunState.avgPaceSecPerMile > 0) "${formatPace(liveRunState.avgPaceSecPerMile)} /mi" else "--:-- /mi"
                )
                MetricCell(
                    label = "EST. CALORIES",
                    value = "${liveRunState.estimatedCalories} kcal"
                )
                MetricCell(
                    label = "WEEKLY TOTAL",
                    value = "${String.format("%.1f", totalMiles)} mi"
                )
            }

            // Dynamic Canvas Route Trace
            RouteTraceCanvas(
                points = liveRunState.routePoints,
                isTracking = liveRunState.isTracking
            )

            if (showPermissionDeniedBanner) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Location permission denied. Grant location for GPS or log miles manually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onManualLogClick) {
                            Text("Manual")
                        }
                    }
                }
            }

            if (liveRunState.gpsError != null) {
                Text(
                    text = liveRunState.gpsError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EnergyCoral
                )
            }

            // Controls
            if (!liveRunState.isTracking) {
                Button(
                    onClick = onStartClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_run_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start Live Mile Run",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (liveRunState.isPaused) {
                        Button(
                            onClick = onResumeClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("resume_run_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Resume")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPauseClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("pause_run_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VoltLime)
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pause")
                        }
                    }
                    Button(
                        onClick = onFinishClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("finish_run_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Finish", fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(
                    onClick = onDiscardClick,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Discard Active Run", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RouteTraceCanvas(
    points: List<GpsCoordinate>,
    isTracking: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E141C), Color(0xFF16202C))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridStepX = size.width / 8f
            val gridStepY = size.height / 4f
            for (i in 1..7) {
                drawLine(
                    color = Color(0xFF222E3E),
                    start = Offset(gridStepX * i, 0f),
                    end = Offset(gridStepX * i, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            for (j in 1..3) {
                drawLine(
                    color = Color(0xFF222E3E),
                    start = Offset(0f, gridStepY * j),
                    end = Offset(size.width, gridStepY * j),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.size >= 2) {
                val minLat = points.minOf { it.latitude }
                val maxLat = points.maxOf { it.latitude }
                val minLon = points.minOf { it.longitude }
                val maxLon = points.maxOf { it.longitude }
                val latSpan = (maxLat - minLat).coerceAtLeast(0.0001)
                val lonSpan = (maxLon - minLon).coerceAtLeast(0.0001)
                val pad = 16.dp.toPx()
                val w = size.width - pad * 2
                val h = size.height - pad * 2

                val path = Path()
                points.forEachIndexed { idx, p ->
                    val x = pad + ((p.longitude - minLon) / lonSpan).toFloat() * w
                    val y = pad + (1f - ((p.latitude - minLat) / latSpan).toFloat()) * h
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }

                drawPath(
                    path = path,
                    color = VoltLime,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val last = points.last()
                val lx = pad + ((last.longitude - minLon) / lonSpan).toFloat() * w
                val ly = pad + (1f - ((last.latitude - minLat) / latSpan).toFloat()) * h
                drawCircle(color = ElectricCyan, radius = 6.dp.toPx(), center = Offset(lx, ly))
            } else {
                val midY = size.height / 2f
                drawLine(
                    color = if (isTracking) ElectricCyan.copy(alpha = 0.6f) else Color(0xFF2E3C50),
                    start = Offset(16.dp.toPx(), midY),
                    end = Offset(size.width - 16.dp.toPx(), midY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Text(
            text = when {
                points.size >= 2 -> "GPS Route (${points.size} pts)"
                isTracking -> "Acquiring movement route..."
                else -> "Live GPS route preview"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        )
    }
}

@Composable
private fun RunHistoryCard(
    run: RunSession,
    isAnalyzing: Boolean,
    onAnalyze: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ElectricCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = run.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${run.sourceEnum.label} • ${run.caloriesBurned} kcal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete run",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCell(label = "DISTANCE", value = "${String.format("%.2f", run.distanceMiles)} mi")
                MetricCell(label = "TIME", value = formatDuration(run.durationSeconds))
                MetricCell(label = "AVG PACE", value = "${formatPace(run.avgPaceSecPerMile)} /mi")
            }

            if (!run.notes.isNullOrBlank()) {
                Text(
                    text = run.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!run.aiFeedback.isNullOrBlank()) {
                Surface(
                    color = VoltLime.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = VoltLime,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AI COACH ANALYSIS",
                                style = MaterialTheme.typography.labelSmall,
                                color = VoltLime
                            )
                        }
                        Text(
                            text = run.aiFeedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onAnalyze,
                    enabled = !isAnalyzing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("analyze_run_button_${run.id}"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.55f))
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = VoltLime
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyzing pace & splits...")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = VoltLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyze Run with AI Coach", color = VoltLime)
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveLiveRunDialog(
    liveRunState: LiveRunUiState,
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit
) {
    var title by remember { mutableStateOf("Outdoor Mile Run") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Mile Run") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${String.format("%.2f", liveRunState.distanceMiles.coerceAtLeast(0.01))} mi in ${formatDuration(liveRunState.elapsedSeconds.coerceAtLeast(1L))}",
                    style = MaterialTheme.typography.titleMedium,
                    color = VoltLime
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Run Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 500) notes = it },
                    label = { Text("How did it feel? (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(title, notes.takeIf { it.isNotBlank() }) }) {
                Text("Save Run")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ManualRunDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, Int, Int, String?) -> Unit
) {
    var title by remember { mutableStateOf("Track / Treadmill Run") }
    var milesText by remember { mutableStateOf("2.0") }
    var minutesText by remember { mutableStateOf("18") }
    var secondsText by remember { mutableStateOf("30") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Mile Run") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Run Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = milesText,
                    onValueChange = { milesText = it },
                    label = { Text("Distance (miles)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_miles_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = secondsText,
                        onValueChange = { secondsText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Seconds") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 500) notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val miles = (milesText.toDoubleOrNull() ?: 1.0).coerceIn(0.01, 200.0)
                    val mins = (minutesText.toIntOrNull() ?: 10).coerceIn(0, 600)
                    val secs = (secondsText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    onSave(title, miles, mins, secs, notes.takeIf { it.isNotBlank() })
                },
                modifier = Modifier.testTag("confirm_manual_run_button")
            ) {
                Text("Save Run")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatDuration(totalSeconds: Long): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hrs > 0) {
        String.format("%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format("%02d:%02d", mins, secs)
    }
}

private fun formatPace(paceSecPerMile: Long): String {
    val mins = paceSecPerMile / 60
    val secs = paceSecPerMile % 60
    return String.format("%d:%02d", mins, secs)
}
