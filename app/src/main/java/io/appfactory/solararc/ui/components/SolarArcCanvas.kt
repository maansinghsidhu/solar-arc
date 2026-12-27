package io.appfactory.solararc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.solararc.R
import io.appfactory.solararc.domain.model.LunarPathPoint
import io.appfactory.solararc.domain.model.SolarPathPoint
import io.appfactory.solararc.ui.theme.LocalSolarArcExtras
import io.appfactory.solararc.ui.theme.SolarArcExtras
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class OrbitChartFrame(val leftPad: Float, val topPad: Float, val chartW: Float, val chartH: Float) {
    fun elevToY(elevDeg: Double): Float {
        val norm = ((90.0 - elevDeg.coerceIn(-45.0, 90.0)) / 135.0).toFloat()
        return topPad + norm * chartH
    }

    fun hourToX(hourFrac: Float): Float = leftPad + (hourFrac / 24f).coerceIn(0f, 1f) * chartW
}

@Composable
fun SolarArcOrbitCanvas(
    solarPath: List<SolarPathPoint>,
    lunarPath: List<LunarPathPoint>,
    scrubMinuteOfDay: Int,
    solarElevationDeg: Double,
    lunarElevationDeg: Double,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSolarArcExtras.current
    val surfaceMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val textMeasurer = rememberTextMeasurer()
    val chartDesc = stringResource(R.string.cd_orbit_chart)

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(196.dp)
            .semantics { contentDescription = chartDesc },
    ) {
        val leftPad = 38.dp.toPx()
        val rightPad = 18.dp.toPx()
        val topPad = 18.dp.toPx()
        val bottomPad = 28.dp.toPx()
        val frame =
            OrbitChartFrame(
                leftPad = leftPad,
                topPad = topPad,
                chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f),
                chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f),
            )

        drawOrbitZonesAndGrid(frame, extras, surfaceBg)
        drawSolarAndLunarCurves(frame, solarPath, lunarPath, extras)
        drawScrubbedMarkers(frame, scrubMinuteOfDay, solarElevationDeg, lunarElevationDeg, extras)
        drawAxisLabels(textMeasurer, surfaceMuted, frame)
    }
}

private fun DrawScope.drawOrbitZonesAndGrid(frame: OrbitChartFrame, extras: SolarArcExtras, frameBg: Color) {
    val horizonY = frame.elevToY(0.0)
    val goldenTopY = frame.elevToY(6.0)
    val goldenBotY = frame.elevToY(-4.0)
    val blueBotY = frame.elevToY(-6.0)

    drawRect(
        color = extras.nightSkyTint.copy(alpha = 0.55f),
        topLeft = Offset(frame.leftPad, horizonY),
        size = Size(frame.chartW, (frame.topPad + frame.chartH) - horizonY),
    )
    drawRect(
        color = extras.goldenHourBand,
        topLeft = Offset(frame.leftPad, goldenTopY),
        size = Size(frame.chartW, (goldenBotY - goldenTopY).coerceAtLeast(1f)),
    )
    drawRect(
        color = extras.blueHourBand,
        topLeft = Offset(frame.leftPad, goldenBotY),
        size = Size(frame.chartW, (blueBotY - goldenBotY).coerceAtLeast(1f)),
    )
    drawRect(
        color = frameBg,
        topLeft = Offset(frame.leftPad, frame.topPad),
        size = Size(frame.chartW, frame.chartH),
        style = Stroke(1.dp.toPx()),
    )
    for (deg in listOf(60.0, 30.0)) {
        val y = frame.elevToY(deg)
        drawLine(
            color = extras.horizonGrid.copy(alpha = 0.35f),
            start = Offset(frame.leftPad, y),
            end = Offset(frame.leftPad + frame.chartW, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
        )
    }
    drawLine(
        color = extras.horizonGrid,
        start = Offset(frame.leftPad, horizonY),
        end = Offset(frame.leftPad + frame.chartW, horizonY),
        strokeWidth = 1.5.dp.toPx(),
    )
}

private fun DrawScope.drawSolarAndLunarCurves(
    frame: OrbitChartFrame,
    solarPath: List<SolarPathPoint>,
    lunarPath: List<LunarPathPoint>,
    extras: SolarArcExtras,
) {
    if (lunarPath.size >= 2) {
        val moonStroke = Path()
        lunarPath.forEachIndexed { idx, pt ->
            val x = frame.hourToX(idx.toFloat())
            val y = frame.elevToY(pt.elevationDeg)
            if (idx == 0) moonStroke.moveTo(x, y) else moonStroke.lineTo(x, y)
        }
        drawPath(
            path = moonStroke,
            color = extras.lunarSilver.copy(alpha = 0.72f),
            style =
            Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            ),
        )
    }

    if (solarPath.size >= 2) {
        val sunStroke = Path()
        solarPath.forEachIndexed { idx, pt ->
            val x = frame.hourToX(idx.toFloat())
            val y = frame.elevToY(pt.elevationDeg)
            if (idx == 0) sunStroke.moveTo(x, y) else sunStroke.lineTo(x, y)
        }
        drawPath(
            path = sunStroke,
            brush =
            Brush.horizontalGradient(
                colors = listOf(extras.blueHourBand.copy(alpha = 0.9f), extras.solarGold, extras.twilightCoral),
            ),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawScrubbedMarkers(
    frame: OrbitChartFrame,
    scrubMinuteOfDay: Int,
    solarElevationDeg: Double,
    lunarElevationDeg: Double,
    extras: SolarArcExtras,
) {
    val scrubX = frame.hourToX(scrubMinuteOfDay.coerceIn(0, 1439) / 60f)
    drawLine(
        color = extras.solarGold.copy(alpha = 0.45f),
        start = Offset(scrubX, frame.topPad),
        end = Offset(scrubX, frame.topPad + frame.chartH),
        strokeWidth = 1.2.dp.toPx(),
    )

    val moonPt = Offset(scrubX, frame.elevToY(lunarElevationDeg))
    drawCircle(color = extras.lunarSilver, radius = 5.dp.toPx(), center = moonPt)

    val sunY = frame.elevToY(solarElevationDeg)
    drawCircle(
        brush =
        Brush.radialGradient(
            colors = listOf(extras.solarGold.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(scrubX, sunY),
            radius = 18.dp.toPx(),
        ),
        radius = 18.dp.toPx(),
        center = Offset(scrubX, sunY),
    )
    drawCircle(color = extras.solarGold, radius = 6.5.dp.toPx(), center = Offset(scrubX, sunY))
}

private fun DrawScope.drawAxisLabels(textMeasurer: TextMeasurer, labelColor: Color, frame: OrbitChartFrame) {
    val style = TextStyle(color = labelColor, fontSize = 10.sp)
    listOf(60 to "60°", 0 to "0°", -30 to "-30°").forEach { (deg, text) ->
        val measured = textMeasurer.measure(text, style)
        drawText(measured, topLeft = Offset(2.dp.toPx(), frame.elevToY(deg.toDouble()) - measured.size.height / 2f))
    }
    listOf(0, 6, 12, 18, 24).forEach { hr ->
        val label = "%02d".format(Locale.US, hr)
        val measured = textMeasurer.measure(label, style)
        val rawX = frame.hourToX(hr.toFloat()) - measured.size.width / 2f
        val x = rawX.coerceIn(frame.leftPad, frame.leftPad + frame.chartW - measured.size.width)
        drawText(measured, topLeft = Offset(x, frame.topPad + frame.chartH + 4.dp.toPx()))
    }
}

@Composable
fun MoonPhaseDiskCanvas(illuminationFraction: Double, elongationDeg: Double, modifier: Modifier = Modifier) {
    val extras = LocalSolarArcExtras.current
    val darkShadow = MaterialTheme.colorScheme.surfaceVariant
    val diskDesc = stringResource(R.string.cd_moon_disk)
    Canvas(
        modifier = modifier.semantics { contentDescription = diskDesc },
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = darkShadow, radius = radius, center = center)

        val waxing = elongationDeg in 0.0..180.0
        val steps = 36
        val k = illuminationFraction.coerceIn(0.0, 1.0)
        val litPath = Path()
        for (i in 0..steps) {
            val theta = -PI / 2.0 + PI * i / steps
            val y = (center.y + radius * sin(theta)).toFloat()
            val limbX = (radius * cos(theta)).toFloat()
            val outerX = if (waxing) center.x + limbX else center.x - limbX
            if (i == 0) litPath.moveTo(outerX, y) else litPath.lineTo(outerX, y)
        }
        val terminatorScale = (1.0 - 2.0 * k).toFloat()
        for (i in steps downTo 0) {
            val theta = -PI / 2.0 + PI * i / steps
            val y = (center.y + radius * sin(theta)).toFloat()
            val limbX = (radius * cos(theta)).toFloat() * terminatorScale
            val innerX = if (waxing) center.x + limbX else center.x - limbX
            litPath.lineTo(innerX, y)
        }
        litPath.close()
        drawPath(path = litPath, color = extras.lunarSilver)
        drawCircle(
            color = extras.lunarSilver.copy(alpha = 0.45f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}
