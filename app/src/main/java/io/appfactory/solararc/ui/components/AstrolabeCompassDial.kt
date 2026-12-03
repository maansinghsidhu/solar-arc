package io.appfactory.solararc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import io.appfactory.solararc.domain.math.MathUtils
import io.appfactory.solararc.ui.theme.LocalSolarArcExtras
import io.appfactory.solararc.ui.theme.SolarArcExtras
import kotlin.math.cos
import kotlin.math.sin

private data class DialGeometry(val center: Offset, val outerR: Float, val innerR: Float, val headingDeg: Double)

@Composable
fun AstrolabeCompassDial(data: CompassDialData, modifier: Modifier = Modifier) {
    val extras = LocalSolarArcExtras.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val primary = MaterialTheme.colorScheme.primary
    val textMeasurer = rememberTextMeasurer()
    val dialDesc = stringResource(R.string.cd_astrolabe_dial)

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = dialDesc },
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension * 0.44f
        val innerR = outerR * 0.84f
        val geom = DialGeometry(center, outerR, innerR, data.trueHeadingDeg)

        drawAltitudeRings(geom, extras)
        drawDegreeTicks(geom, extras.compassBrass, muted)
        drawCardinalLabels(textMeasurer, geom, onSurface, extras.twilightCoral)
        drawSolarAndLunarMarkers(geom, data, extras)
        drawSpiritBubbleAndLubber(geom, data, primary, muted, extras.twilightCoral)
    }
}

private fun DrawScope.drawAltitudeRings(geom: DialGeometry, extras: SolarArcExtras) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
    drawCircle(
        color = extras.compassBrass.copy(alpha = 0.65f),
        radius = geom.outerR,
        center = geom.center,
        style = Stroke(2.dp.toPx()),
    )
    drawCircle(
        color = extras.horizonGrid.copy(alpha = 0.7f),
        radius = geom.innerR,
        center = geom.center,
        style = Stroke(1.5.dp.toPx()),
    )
    drawCircle(
        color = extras.horizonGrid.copy(alpha = 0.4f),
        radius = geom.innerR * 0.66f,
        center = geom.center,
        style = Stroke(1.dp.toPx(), pathEffect = dash),
    )
    drawCircle(
        color = extras.horizonGrid.copy(alpha = 0.4f),
        radius = geom.innerR * 0.33f,
        center = geom.center,
        style = Stroke(1.dp.toPx(), pathEffect = dash),
    )
}

private fun DrawScope.drawSolarAndLunarMarkers(geom: DialGeometry, data: CompassDialData, extras: SolarArcExtras) {
    val spokeDash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    data.sunriseAzimuthDeg?.let { az ->
        drawLine(
            color = extras.solarGold.copy(alpha = 0.75f),
            start = geom.center,
            end = bearingPoint(geom, az, 1f),
            strokeWidth = 2.dp.toPx(),
            pathEffect = spokeDash,
        )
    }
    data.sunsetAzimuthDeg?.let { az ->
        drawLine(
            color = extras.twilightCoral.copy(alpha = 0.75f),
            start = geom.center,
            end = bearingPoint(geom, az, 1f),
            strokeWidth = 2.dp.toPx(),
            pathEffect = spokeDash,
        )
    }

    val abovePoints = data.solarPath.filter { it.elevationDeg >= -2.0 }
    if (abovePoints.size >= 2) {
        val arcPath = Path()
        abovePoints.forEachIndexed { idx, pt ->
            val frac = ((90.0 - pt.elevationDeg.coerceIn(0.0, 90.0)) / 90.0).toFloat()
            val p = bearingPoint(geom, pt.azimuthDeg, frac)
            if (idx == 0) arcPath.moveTo(p.x, p.y) else arcPath.lineTo(p.x, p.y)
        }
        drawPath(
            path = arcPath,
            color = extras.solarGold.copy(alpha = 0.85f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
    }

    val moonFrac = ((90.0 - data.moonElevationDeg.coerceIn(0.0, 90.0)) / 90.0).toFloat()
    val moonPt = bearingPoint(geom, data.moonAzimuthDeg, moonFrac)
    drawCircle(color = extras.lunarSilver, radius = 6.dp.toPx(), center = moonPt)

    val sunFrac = ((90.0 - data.sunElevationDeg.coerceIn(0.0, 90.0)) / 90.0).toFloat()
    val sunPt = bearingPoint(geom, data.sunAzimuthDeg, sunFrac)
    drawCircle(color = extras.solarGold.copy(alpha = 0.35f), radius = 14.dp.toPx(), center = sunPt)
    drawCircle(color = extras.solarGold, radius = 7.5.dp.toPx(), center = sunPt)
}

private fun DrawScope.drawSpiritBubbleAndLubber(
    geom: DialGeometry,
    data: CompassDialData,
    primary: Color,
    muted: Color,
    lubberColor: Color,
) {
    val bubbleDx = (data.rollDeg.coerceIn(-30.0, 30.0) / 30.0 * 18.dp.toPx()).toFloat()
    val bubbleDy = (data.pitchDeg.coerceIn(-30.0, 30.0) / 30.0 * 18.dp.toPx()).toFloat()
    drawCircle(
        color = muted.copy(alpha = 0.3f),
        radius = 14.dp.toPx(),
        center = geom.center,
        style = Stroke(1.dp.toPx()),
    )
    drawCircle(
        color = primary.copy(alpha = 0.8f),
        radius = 4.5.dp.toPx(),
        center = Offset(geom.center.x + bubbleDx, geom.center.y + bubbleDy),
    )

    val lubberTip = Offset(geom.center.x, geom.center.y - geom.outerR - 4.dp.toPx())
    val lubberPath =
        Path().apply {
            moveTo(lubberTip.x, lubberTip.y + 12.dp.toPx())
            lineTo(lubberTip.x - 6.dp.toPx(), lubberTip.y)
            lineTo(lubberTip.x + 6.dp.toPx(), lubberTip.y)
            close()
        }
    drawPath(path = lubberPath, color = lubberColor)
}

private fun bearingPoint(geom: DialGeometry, azimuthDeg: Double, radiusFrac: Float): Offset {
    val relRad = MathUtils.degToRad(azimuthDeg - geom.headingDeg - 90.0)
    val r = geom.innerR * radiusFrac.coerceIn(0f, 1.05f)
    return Offset(
        x = geom.center.x + (r * cos(relRad)).toFloat(),
        y = geom.center.y + (r * sin(relRad)).toFloat(),
    )
}

private fun DrawScope.drawDegreeTicks(geom: DialGeometry, majorColor: Color, minorColor: Color) {
    for (deg in 0 until 360 step 5) {
        val isMajor = deg % 30 == 0
        val angleRad = MathUtils.degToRad(deg - geom.headingDeg - 90.0)
        val startR = if (isMajor) geom.innerR + 2.dp.toPx() else (geom.innerR + geom.outerR) / 2f
        val sx = geom.center.x + (startR * cos(angleRad)).toFloat()
        val sy = geom.center.y + (startR * sin(angleRad)).toFloat()
        val ex = geom.center.x + (geom.outerR * cos(angleRad)).toFloat()
        val ey = geom.center.y + (geom.outerR * sin(angleRad)).toFloat()
        drawLine(
            color = if (isMajor) majorColor else minorColor.copy(alpha = 0.45f),
            start = Offset(sx, sy),
            end = Offset(ex, ey),
            strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
        )
    }
}

private fun DrawScope.drawCardinalLabels(
    textMeasurer: TextMeasurer,
    geom: DialGeometry,
    normalColor: Color,
    northColor: Color,
) {
    val labelR = geom.outerR + 13.dp.toPx()
    val cardinals = listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0)
    cardinals.forEach { (label, deg) ->
        val angleRad = MathUtils.degToRad(deg - geom.headingDeg - 90.0)
        val style = TextStyle(color = if (label == "N") northColor else normalColor, fontSize = 12.sp)
        val measured = textMeasurer.measure(label, style)
        val cx = geom.center.x + (labelR * cos(angleRad)).toFloat() - measured.size.width / 2f
        val cy = geom.center.y + (labelR * sin(angleRad)).toFloat() - measured.size.height / 2f
        drawText(measured, topLeft = Offset(cx, cy))
    }
}

@Composable
fun ShadowVectorCanvas(
    objectHeightMeters: Double,
    shadowLengthMeters: Double?,
    shadowBearingDeg: Double,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSolarArcExtras.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val diagramDesc = stringResource(R.string.cd_shadow_diagram)

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .aspectRatio(1.4f)
            .semantics { contentDescription = diagramDesc },
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.40f
        drawCircle(
            color = extras.horizonGrid.copy(alpha = 0.55f),
            radius = maxR,
            center = center,
            style = Stroke(1.5.dp.toPx()),
        )
        drawCircle(
            color = extras.horizonGrid.copy(alpha = 0.35f),
            radius = maxR * 0.5f,
            center = center,
            style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))),
        )
        val labelGeom = DialGeometry(center, maxR * 0.9f, maxR * 0.7f, 0.0)
        drawCardinalLabels(textMeasurer, labelGeom, muted, extras.twilightCoral)

        if (shadowLengthMeters != null && objectHeightMeters > 0.0) {
            val ratio = (shadowLengthMeters / objectHeightMeters).coerceIn(0.05, 6.0)
            val normLen = (ratio / 6.0).toFloat().coerceIn(0.12f, 0.95f)
            val rad = MathUtils.degToRad(shadowBearingDeg - 90.0)
            val tipX = center.x + (maxR * normLen * cos(rad)).toFloat()
            val tipY = center.y + (maxR * normLen * sin(rad)).toFloat()
            drawLine(
                color = onSurface.copy(alpha = 0.85f),
                start = center,
                end = Offset(tipX, tipY),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = extras.solarGold, radius = 6.dp.toPx(), center = center)
        } else {
            drawCircle(color = extras.lunarSilver, radius = 6.dp.toPx(), center = center)
        }
    }
}
