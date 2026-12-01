package io.appfactory.solararc.domain.math

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin offline geomagnetic declination estimator using WMM2025 degree-4
 * Gauss spherical harmonic coefficients and secular variation.
 */
object GeomagneticDeclinationEngine {
    private const val REFERENCE_EPOCH = 2025.0

    private data class GaussCoeff(
        val n: Int,
        val m: Int,
        val g0: Double,
        val h0: Double,
        val gDot: Double,
        val hDot: Double,
    )

    private val coeffs = listOf(
        GaussCoeff(1, 0, -29350.0, 0.0, 12.0, 0.0),
        GaussCoeff(1, 1, -1410.3, 4545.5, 9.7, -21.5),
        GaussCoeff(2, 0, -2556.2, 0.0, -11.6, 0.0),
        GaussCoeff(2, 1, 2950.9, -3133.6, -5.2, -27.7),
        GaussCoeff(2, 2, 1648.7, -815.1, -8.0, -25.3),
        GaussCoeff(3, 0, 1360.9, 0.0, -1.3, 0.0),
        GaussCoeff(3, 1, -2404.2, -56.6, -4.2, 0.8),
        GaussCoeff(3, 2, 1243.8, 237.5, 2.3, -0.2),
        GaussCoeff(3, 3, 453.6, -549.5, -15.6, -5.9),
        GaussCoeff(4, 0, 895.0, 0.0, -1.6, 0.0),
        GaussCoeff(4, 1, 799.5, 278.6, -2.4, -1.1),
        GaussCoeff(4, 2, 55.7, -133.9, -6.0, 4.1),
        GaussCoeff(4, 3, -281.1, 212.0, 5.6, 1.6),
        GaussCoeff(4, 4, 12.1, -375.6, -7.0, -4.4),
    )

    fun declinationDegrees(latitudeDeg: Double, longitudeDeg: Double, decimalYear: Double = 2025.5): Double {
        val dt = (decimalYear - REFERENCE_EPOCH).coerceIn(-15.0, 15.0)
        val clampedLat = latitudeDeg.coerceIn(-89.9, 89.9)
        val colatRad = MathUtils.degToRad(90.0 - clampedLat)
        val lonRad = MathUtils.degToRad(longitudeDeg)
        val mu = cos(colatRad)
        val s = sin(colatRad).coerceAtLeast(1e-6)

        val (p, dp) = computeSchmidtLegendre(mu, s)
        var xNorth = 0.0
        var yEast = 0.0

        for (c in coeffs) {
            val g = c.g0 + dt * c.gDot
            val h = c.h0 + dt * c.hDot
            val mLon = c.m * lonRad
            val cosMLon = cos(mLon)
            val sinMLon = sin(mLon)

            xNorth += (g * cosMLon + h * sinMLon) * dp[c.n][c.m]
            if (c.m > 0) {
                yEast += c.m * (g * sinMLon - h * cosMLon) * p[c.n][c.m] / s
            }
        }
        return MathUtils.radToDeg(atan2(yEast, xNorth))
    }
}

private fun computeSchmidtLegendre(mu: Double, s: Double): Pair<Array<DoubleArray>, Array<DoubleArray>> {
    val p = Array(5) { DoubleArray(5) }
    val dp = Array(5) { DoubleArray(5) }
    p[0][0] = 1.0
    dp[0][0] = 0.0
    for (n in 1..4) {
        fillLegendreOrder(n, mu, s, p, dp)
    }
    return p to dp
}

private fun fillLegendreOrder(n: Int, mu: Double, s: Double, p: Array<DoubleArray>, dp: Array<DoubleArray>) {
    for (m in 0..n) {
        if (n == m) {
            val scale = if (n == 1) 1.0 else sqrt((2.0 * n - 1.0) / (2.0 * n))
            p[n][m] = s * p[n - 1][m - 1] * scale
            dp[n][m] = (mu * p[n - 1][m - 1] + s * dp[n - 1][m - 1]) * scale
        } else {
            val denom = sqrt((n * n - m * m).toDouble())
            val kPrev =
                if (n >= 2 && m <= n - 2) {
                    sqrt(((n - 1) * (n - 1) - m * m).toDouble()) / denom
                } else {
                    0.0
                }
            val factor = (2.0 * n - 1.0) / denom
            val prev2P = if (n >= 2) p[n - 2][m] else 0.0
            val prev2Dp = if (n >= 2) dp[n - 2][m] else 0.0
            p[n][m] = factor * mu * p[n - 1][m] - kPrev * prev2P
            dp[n][m] = factor * (-s * p[n - 1][m] + mu * dp[n - 1][m]) - kPrev * prev2Dp
        }
    }
}
