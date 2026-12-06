package io.appfactory.solararc.ui.screens.compass

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.solararc.R
import io.appfactory.solararc.data.repository.EphemerisSnapshot
import io.appfactory.solararc.domain.math.ArCameraConfig
import io.appfactory.solararc.domain.math.ArCameraPose
import io.appfactory.solararc.domain.math.ArSkyProjectionEngine
import io.appfactory.solararc.domain.math.CompassMath
import io.appfactory.solararc.domain.math.CompassReading
import io.appfactory.solararc.ui.components.AstrolabeCompassDial
import io.appfactory.solararc.ui.components.CompassDialData
import io.appfactory.solararc.ui.components.Formatters
import io.appfactory.solararc.ui.theme.DarkSolarExtras
import io.appfactory.solararc.ui.theme.SolarArcExtras
import io.appfactory.solararc.ui.theme.TabularMetricStyle
import io.appfactory.solararc.ui.viewmodel.ObservatoryUiState
import kotlin.math.roundToInt

@Composable
fun CompassAndArScreen(
    state: ObservatoryUiState,
    onScrubMinute: (Int) -> Unit,
    onUpdateCompass: (sensorsActive: Boolean?, simHeadingDeg: Double?, simPitchDeg: Double) -> Unit,
    onEnableProPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var arModeSelected by rememberSaveable { mutableStateOf(false) }
    var manualPitchDeg by rememberSaveable { mutableFloatStateOf(20f) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> onUpdateCompass(true, null, manualPitchDeg.toDouble())
                    Lifecycle.Event.ON_PAUSE -> onUpdateCompass(false, null, manualPitchDeg.toDouble())
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            onUpdateCompass(true, null, manualPitchDeg.toDouble())
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onUpdateCompass(false, null, manualPitchDeg.toDouble())
        }
    }

    val snapshot = state.snapshot
    val compass = state.compassReading

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            CompassModeSwitcher(
                arModeSelected = arModeSelected,
                arUnlocked = state.arOverlayUnlocked,
                onSelectMode = { arModeSelected = it },
            )
        }
        if (snapshot != null && compass != null) {
            item { CompassHeadingReadoutCard(compass = compass, isSimulated = state.isCompassSimulated) }
            item {
                CompassMainPanel(
                    arModeSelected = arModeSelected,
                    state = state,
                    snapshot = snapshot,
                    compass = compass,
                    manualPitchDeg = manualPitchDeg,
                    onScrubMinute = onScrubMinute,
                    onEnableProPreview = onEnableProPreview,
                )
            }
            item {
                ManualHeadingCalibrationCard(
                    compass = compass,
                    manualPitchDeg = manualPitchDeg,
                    showPitchControl = arModeSelected && state.arOverlayUnlocked,
                    onHeadingChange = { heading ->
                        onUpdateCompass(null, heading.toDouble(), manualPitchDeg.toDouble())
                    },
                    onPitchChange = { pitch ->
                        manualPitchDeg = pitch
                        onUpdateCompass(null, compass.magneticAzimuthDeg, pitch.toDouble())
                    },
                )
            }
        }
    }
}

@Composable
private fun CompassModeSwitcher(arModeSelected: Boolean, arUnlocked: Boolean, onSelectMode: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !arModeSelected,
            onClick = { onSelectMode(false) },
            label = {
                Text(
                    stringResource(R.string.compass_mode_dial),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            modifier = Modifier.weight(1f).testTag("btn_mode_dial"),
        )
        FilterChip(
            selected = arModeSelected,
            onClick = { onSelectMode(true) },
            label = {
                Text(
                    text =
                    stringResource(
                        if (arUnlocked) R.string.compass_mode_ar else R.string.compass_mode_ar_pro,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            modifier = Modifier.weight(1f).testTag("btn_mode_ar"),
        )
    }
}

@Composable
private fun CompassMainPanel(
    arModeSelected: Boolean,
    state: ObservatoryUiState,
    snapshot: EphemerisSnapshot,
    compass: CompassReading,
    manualPitchDeg: Float,
    onScrubMinute: (Int) -> Unit,
    onEnableProPreview: () -> Unit,
) {
    when {
        !arModeSelected -> DialViewportCard(state, snapshot, compass, onScrubMinute)
        state.arOverlayUnlocked -> ArSkyViewportCard(state, compass, manualPitchDeg)
        else -> ProArLockCard(onEnablePro = onEnableProPreview)
    }
}

@Composable
private fun DialViewportCard(
    state: ObservatoryUiState,
    snapshot: EphemerisSnapshot,
    compass: CompassReading,
    onScrubMinute: (Int) -> Unit,
) {
    val timeLabel = Formatters.formatMinuteOfDay(state.scrubMinuteOfDay, state.preferences.use24HourTime)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AstrolabeCompassDial(
                data =
                CompassDialData(
                    trueHeadingDeg = compass.trueAzimuthDeg,
                    sunAzimuthDeg = snapshot.activeSolarPosition.azimuthDeg,
                    sunElevationDeg = snapshot.activeSolarPosition.elevationDeg,
                    moonAzimuthDeg = snapshot.activeLunarPosition.azimuthDeg,
                    moonElevationDeg = snapshot.activeLunarPosition.elevationDeg,
                    sunriseAzimuthDeg = snapshot.solarDay.sunriseAzimuthDeg,
                    sunsetAzimuthDeg = snapshot.solarDay.sunsetAzimuthDeg,
                    solarPath = snapshot.solarDay.hourlyPath,
                    pitchDeg = compass.pitchDeg,
                    rollDeg = compass.rollDeg,
                ),
            )
            val timeLabel = Formatters.formatMinuteOfDay(state.scrubMinuteOfDay, state.preferences.use24HourTime)
            val scrubCd = stringResource(R.string.compass_cd_time_scrub)
            Text(
                text = stringResource(R.string.compass_time_scrub, timeLabel),
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = state.scrubMinuteOfDay.toFloat(),
                onValueChange = { onScrubMinute(it.roundToInt()) },
                valueRange = 0f..1439f,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = scrubCd
                        stateDescription = timeLabel
                    }
                    .testTag("slider_compass_time"),
            )
        }
    }
}

@Composable
private fun CompassHeadingReadoutCard(compass: CompassReading, isSimulated: Boolean) {
    val dirLabel = CompassMath.cardinalDirectionLabel(compass.trueAzimuthDeg)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text =
                    stringResource(
                        if (isSimulated) R.string.compass_heading_simulated else R.string.compass_heading_true,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${compass.trueAzimuthDeg.roundToInt()}° $dirLabel",
                    style = TabularMetricStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.compass_declination),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = "%+.1f°".format(compass.declinationDeg), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ArSkyViewportCard(state: ObservatoryUiState, compass: CompassReading, manualPitchDeg: Float) {
    val context = LocalContext.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var useLiveCamera by rememberSaveable { mutableStateOf(hasCameraPerm) }

    CameraPermissionResumeEffect { grantedNow ->
        hasCameraPerm = grantedNow
        if (!grantedNow) useLiveCamera = false
    }

    val permLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPerm = granted
            useLiveCamera = granted
        }

    val snapshot = state.snapshot ?: return
    val effectivePitch = if (state.isCompassSimulated) manualPitchDeg.toDouble() else compass.pitchDeg
    val sunSummary =
        stringResource(
            R.string.compass_sun_summary,
            Formatters.formatAzimuth(snapshot.activeSolarPosition.azimuthDeg),
            Formatters.formatElevation(snapshot.activeSolarPosition.elevationDeg),
        )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ArViewportBox(
                state = state,
                pose = ArCameraPose(compass.trueAzimuthDeg, effectivePitch, compass.rollDeg),
                liveCameraActive = useLiveCamera && hasCameraPerm,
            )
            ArViewportControlsRow(
                sunSummary = sunSummary,
                hasCameraPerm = hasCameraPerm,
                useLiveCamera = useLiveCamera,
                onToggleClick = {
                    if (!hasCameraPerm) {
                        permLauncher.launch(Manifest.permission.CAMERA)
                    } else {
                        useLiveCamera = !useLiveCamera
                    }
                },
            )
        }
    }
}

@Composable
private fun CameraPermissionResumeEffect(onResult: (Boolean) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val grantedNow =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                    onResult(grantedNow)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
private fun ArViewportControlsRow(
    sunSummary: String,
    hasCameraPerm: Boolean,
    useLiveCamera: Boolean,
    onToggleClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = sunSummary,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        OutlinedButton(onClick = onToggleClick, modifier = Modifier.testTag("btn_ar_camera_toggle")) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            val btnText =
                stringResource(
                    when {
                        !hasCameraPerm -> R.string.compass_btn_enable_camera
                        useLiveCamera -> R.string.compass_btn_starfield
                        else -> R.string.compass_btn_live_cam
                    },
                )
            Text(btnText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ArViewportBox(state: ObservatoryUiState, pose: ArCameraPose, liveCameraActive: Boolean) {
    Box(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(Color(0xFF070B16)),
    ) {
        if (liveCameraActive) {
            CameraXPreviewSurface(modifier = Modifier.fillMaxSize())
        }
        ArSkyOverlayCanvas(
            state = state,
            pose = pose,
            config = ArCameraConfig(hfovDeg = state.preferences.arFovDegrees, vfovDeg = 48.0),
            modifier = Modifier.fillMaxSize(),
        )
        Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            shape = MaterialTheme.shapes.extraSmall,
            color = Color(0xAA0B1020),
        ) {
            Text(
                text =
                stringResource(
                    if (liveCameraActive) R.string.compass_badge_camerax else R.string.compass_badge_starfield,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFDE68A),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun CameraXPreviewSurface(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView =
        remember {
            PreviewView(context).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
        }

    DisposableEffect(lifecycleOwner) {
        var disposed = false
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        future.addListener(
            {
                if (!disposed) {
                    runCatching {
                        val provider = future.get()
                        val preview = Preview.Builder().build().apply { surfaceProvider = previewView.surfaceProvider }
                        provider.unbindAll()
                        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                    }
                }
            },
            executor,
        )
        onDispose {
            disposed = true
            runCatching {
                if (future.isDone) future.get().unbindAll()
            }
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@Composable
private fun ArSkyOverlayCanvas(
    state: ObservatoryUiState,
    pose: ArCameraPose,
    config: ArCameraConfig,
    modifier: Modifier = Modifier,
) {
    val snapshot = state.snapshot ?: return
    val extras = DarkSolarExtras
    val textMeasurer = rememberTextMeasurer()
    val arOverlayDesc = stringResource(R.string.cd_ar_overlay)

    Canvas(modifier = modifier.semantics { contentDescription = arOverlayDesc }) {
        drawArHorizonAndMarkers(textMeasurer, pose, config, extras)
        drawArSunTrajectory(snapshot, pose, config, extras)
        drawArActiveBodies(snapshot, pose, config, extras)
    }
}

private fun DrawScope.drawArHorizonAndMarkers(
    textMeasurer: TextMeasurer,
    pose: ArCameraPose,
    config: ArCameraConfig,
    extras: SolarArcExtras,
) {
    val horizonPts = ArSkyProjectionEngine.projectHorizonRing(pose, config, stepDeg = 10)
    val horizonPath = Path()
    var started = false
    horizonPts.forEach { (_, pt) ->
        if (pt.isInFront) {
            val offset = Offset((pt.xNorm * size.width).toFloat(), (pt.yNorm * size.height).toFloat())
            if (!started) {
                horizonPath.moveTo(offset.x, offset.y)
                started = true
            } else {
                horizonPath.lineTo(offset.x, offset.y)
            }
        } else {
            started = false
        }
    }
    drawPath(
        path = horizonPath,
        color = extras.blueHourBand.copy(alpha = 0.8f),
        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
    )
    ArSkyProjectionEngine.projectCardinalMarkers(pose, config).forEach { marker ->
        if (marker.point.isVisibleInFrame) {
            val pt = Offset((marker.point.xNorm * size.width).toFloat(), (marker.point.yNorm * size.height).toFloat())
            drawCircle(color = extras.compassBrass, radius = 3.dp.toPx(), center = pt)
            val measured = textMeasurer.measure(marker.label, TextStyle(color = Color.White, fontSize = 11.sp))
            drawText(measured, topLeft = Offset(pt.x - measured.size.width / 2f, pt.y + 4.dp.toPx()))
        }
    }
}

private fun DrawScope.drawArSunTrajectory(
    snapshot: EphemerisSnapshot,
    pose: ArCameraPose,
    config: ArCameraConfig,
    extras: SolarArcExtras,
) {
    val sunArcPath = Path()
    var sunStarted = false
    snapshot.solarDay.hourlyPath.forEach { pathPt ->
        val proj = ArSkyProjectionEngine.projectTarget(pathPt.azimuthDeg, pathPt.elevationDeg, pose, config)
        if (proj.isInFront) {
            val px = Offset((proj.xNorm * size.width).toFloat(), (proj.yNorm * size.height).toFloat())
            if (!sunStarted) {
                sunArcPath.moveTo(px.x, px.y)
                sunStarted = true
            } else {
                sunArcPath.lineTo(px.x, px.y)
            }
            if (pathPt.time.hour % 2 == 0) {
                drawCircle(color = extras.solarGold.copy(alpha = 0.7f), radius = 3.dp.toPx(), center = px)
            }
        } else {
            sunStarted = false
        }
    }
    drawPath(path = sunArcPath, color = extras.solarGold, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawArActiveBodies(
    snapshot: EphemerisSnapshot,
    pose: ArCameraPose,
    config: ArCameraConfig,
    extras: SolarArcExtras,
) {
    val sunProj =
        ArSkyProjectionEngine.projectTarget(
            snapshot.activeSolarPosition.azimuthDeg,
            snapshot.activeSolarPosition.elevationDeg,
            pose,
            config,
        )
    if (sunProj.isVisibleInFrame) {
        val pt = Offset((sunProj.xNorm * size.width).toFloat(), (sunProj.yNorm * size.height).toFloat())
        drawCircle(color = extras.solarGold.copy(alpha = 0.35f), radius = 18.dp.toPx(), center = pt)
        drawCircle(color = extras.solarGold, radius = 8.dp.toPx(), center = pt)
    }

    val moonProj =
        ArSkyProjectionEngine.projectTarget(
            snapshot.activeLunarPosition.azimuthDeg,
            snapshot.activeLunarPosition.elevationDeg,
            pose,
            config,
        )
    if (moonProj.isVisibleInFrame) {
        val pt = Offset((moonProj.xNorm * size.width).toFloat(), (moonProj.yNorm * size.height).toFloat())
        drawCircle(color = extras.lunarSilver, radius = 7.dp.toPx(), center = pt)
    }
}

@Composable
private fun ManualHeadingCalibrationCard(
    compass: CompassReading,
    manualPitchDeg: Float,
    showPitchControl: Boolean,
    onHeadingChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val magDeg = compass.magneticAzimuthDeg.roundToInt()
            val magCd = stringResource(R.string.compass_cd_manual_azimuth)
            val magState = stringResource(R.string.compass_state_degrees, magDeg)
            Text(
                text = stringResource(R.string.compass_manual_azimuth, magDeg),
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = compass.magneticAzimuthDeg.toFloat(),
                onValueChange = onHeadingChange,
                valueRange = 0f..359f,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = magCd
                        stateDescription = magState
                    }
                    .testTag("slider_sim_heading"),
            )
            if (showPitchControl) {
                val pitchDeg = manualPitchDeg.roundToInt()
                val pitchCd = stringResource(R.string.compass_cd_camera_pitch)
                val pitchState = stringResource(R.string.compass_state_degrees, pitchDeg)
                Text(
                    stringResource(R.string.compass_camera_pitch, pitchDeg),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = manualPitchDeg,
                    onValueChange = onPitchChange,
                    valueRange = -20f..75f,
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = pitchCd
                            stateDescription = pitchState
                        }
                        .testTag("slider_ar_pitch"),
                )
            }
        }
    }
}

@Composable
private fun ProArLockCard(onEnablePro: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.compass_ar_lock_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.compass_ar_lock_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onEnablePro, modifier = Modifier.testTag("btn_unlock_ar_pro")) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.compass_btn_enable_pro))
            }
        }
    }
}
