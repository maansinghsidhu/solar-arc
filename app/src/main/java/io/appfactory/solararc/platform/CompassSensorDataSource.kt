package io.appfactory.solararc.platform

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import io.appfactory.solararc.domain.math.CompassMath
import io.appfactory.solararc.domain.math.CompassReading
import io.appfactory.solararc.domain.math.GeomagneticDeclinationEngine
import io.appfactory.solararc.domain.math.MathUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.asin
import kotlin.math.atan2

interface CompassSensorDataSource {
    val readings: StateFlow<CompassReading>
    val hasHardwareCompass: Boolean

    fun start()

    fun stop()

    fun updateCoordinates(latitudeDeg: Double, longitudeDeg: Double)

    fun setDeclinationOverride(manualDeclinationDeg: Double?)

    fun setSimulationMode(enabled: Boolean)

    fun setSimulatedPose(magneticHeadingDeg: Double, pitchDeg: Double = 25.0, rollDeg: Double = 0.0)
}

class SimulatedCompassDataSource : CompassSensorDataSource {
    private var latDeg: Double = 37.7749
    private var lonDeg: Double = -122.4194
    private var manualDeclination: Double? = null

    private val _readings = MutableStateFlow(buildReading(magneticHeadingDeg = 180.0, pitchDeg = 25.0, rollDeg = 0.0))
    override val readings: StateFlow<CompassReading> = _readings.asStateFlow()
    override val hasHardwareCompass: Boolean = false

    override fun start() = Unit

    override fun stop() = Unit

    override fun updateCoordinates(latitudeDeg: Double, longitudeDeg: Double) {
        latDeg = latitudeDeg
        lonDeg = longitudeDeg
        val curr = _readings.value
        _readings.value = buildReading(curr.magneticAzimuthDeg, curr.pitchDeg, curr.rollDeg)
    }

    override fun setDeclinationOverride(manualDeclinationDeg: Double?) {
        manualDeclination = manualDeclinationDeg
        val curr = _readings.value
        _readings.value = buildReading(curr.magneticAzimuthDeg, curr.pitchDeg, curr.rollDeg)
    }

    override fun setSimulationMode(enabled: Boolean) = Unit

    override fun setSimulatedPose(magneticHeadingDeg: Double, pitchDeg: Double, rollDeg: Double) {
        _readings.value = buildReading(magneticHeadingDeg, pitchDeg, rollDeg)
    }

    private fun buildReading(magneticHeadingDeg: Double, pitchDeg: Double, rollDeg: Double): CompassReading {
        val normMag = MathUtils.normalizeDegrees(magneticHeadingDeg)
        val decl = manualDeclination ?: GeomagneticDeclinationEngine.declinationDegrees(latDeg, lonDeg)
        return CompassReading(
            magneticAzimuthDeg = normMag,
            trueAzimuthDeg = CompassMath.applyDeclination(normMag, decl),
            pitchDeg = pitchDeg.coerceIn(-90.0, 90.0),
            rollDeg = rollDeg.coerceIn(-180.0, 180.0),
            declinationDeg = decl,
            accuracyLevel = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
            isSimulated = true,
            timestampMs = System.currentTimeMillis(),
        )
    }
}

class AndroidCompassSensorDataSource(context: Context) :
    CompassSensorDataSource,
    SensorEventListener {
    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val fallback = SimulatedCompassDataSource()
    private val lastAccel = FloatArray(3)
    private val lastMag = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false
    private var smoothedMagneticAzimuth = 180.0
    private var latDeg = 37.7749
    private var lonDeg = -122.4194
    private var manualDeclination: Double? = null
    private var accuracyLevel = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
    private var manualSimulationActive = false

    @Volatile
    private var isStarted = false

    private val _readings = MutableStateFlow(fallback.readings.value)
    override val readings: StateFlow<CompassReading> = _readings.asStateFlow()

    override val hasHardwareCompass: Boolean
        get() = rotationSensor != null || (accelSensor != null && magSensor != null)

    override fun start() {
        val manager = sensorManager
        if (manager == null || !hasHardwareCompass) {
            manualSimulationActive = true
            return
        }
        if (isStarted) return
        if (rotationSensor != null) {
            manager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            magSensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        }
        isStarted = true
    }

    override fun stop() {
        if (!isStarted) return
        sensorManager?.unregisterListener(this)
        isStarted = false
    }

    override fun updateCoordinates(latitudeDeg: Double, longitudeDeg: Double) {
        latDeg = latitudeDeg
        lonDeg = longitudeDeg
        fallback.updateCoordinates(latitudeDeg, longitudeDeg)
        if (manualSimulationActive || !hasHardwareCompass) {
            _readings.value = fallback.readings.value
        }
    }

    override fun setDeclinationOverride(manualDeclinationDeg: Double?) {
        manualDeclination = manualDeclinationDeg
        fallback.setDeclinationOverride(manualDeclinationDeg)
        if (manualSimulationActive || !hasHardwareCompass) {
            _readings.value = fallback.readings.value
        }
    }

    override fun setSimulationMode(enabled: Boolean) {
        manualSimulationActive = enabled || !hasHardwareCompass
        if (manualSimulationActive) {
            _readings.value = fallback.readings.value
        }
    }

    override fun setSimulatedPose(magneticHeadingDeg: Double, pitchDeg: Double, rollDeg: Double) {
        manualSimulationActive = true
        fallback.setSimulatedPose(magneticHeadingDeg, pitchDeg, rollDeg)
        _readings.value = fallback.readings.value
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (manualSimulationActive) return
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                val (az, pitch, roll) = computeRotationOrientation(event.values)
                publishHardwareOrientation(az, pitch, roll)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, lastAccel, 0, 3)
                hasAccel = true
                if (hasMag) {
                    val (az, pitch, roll) = computeAccelMagOrientation(lastAccel, lastMag)
                    publishHardwareOrientation(az, pitch, roll)
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, lastMag, 0, 3)
                hasMag = true
                if (hasAccel) {
                    val (az, pitch, roll) = computeAccelMagOrientation(lastAccel, lastMag)
                    publishHardwareOrientation(az, pitch, roll)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        accuracyLevel = accuracy
    }

    private fun publishHardwareOrientation(rawMagneticAzimuth: Double, pitchDeg: Double, rollDeg: Double) {
        smoothedMagneticAzimuth = CompassMath.smoothAzimuthDeg(smoothedMagneticAzimuth, rawMagneticAzimuth, 0.22)
        val decl = manualDeclination ?: GeomagneticDeclinationEngine.declinationDegrees(latDeg, lonDeg)
        _readings.value =
            CompassReading(
                magneticAzimuthDeg = smoothedMagneticAzimuth,
                trueAzimuthDeg = CompassMath.applyDeclination(smoothedMagneticAzimuth, decl),
                pitchDeg = pitchDeg,
                rollDeg = rollDeg,
                declinationDeg = decl,
                accuracyLevel = accuracyLevel,
                isSimulated = false,
                timestampMs = System.currentTimeMillis(),
            )
    }
}

private fun computeRotationOrientation(values: FloatArray): Triple<Double, Double, Double> {
    val rotMatrix = FloatArray(9)
    SensorManager.getRotationMatrixFromVector(rotMatrix, values)
    val orientation = FloatArray(3)
    SensorManager.getOrientation(rotMatrix, orientation)
    val rawAzimuth = MathUtils.normalizeDegrees(MathUtils.radToDeg(orientation[0].toDouble()))
    val pitchDeg = MathUtils.radToDeg(-orientation[1].toDouble()).coerceIn(-90.0, 90.0)
    val rollDeg = MathUtils.radToDeg(orientation[2].toDouble()).coerceIn(-180.0, 180.0)
    return Triple(rawAzimuth, pitchDeg, rollDeg)
}

private fun computeAccelMagOrientation(accel: FloatArray, mag: FloatArray): Triple<Double, Double, Double> {
    val orient = CompassMath.computeTiltCompensatedOrientation(accel, mag)
    val safePitch = asin(MathUtils.clamp(accel[1] / 9.81, -1.0, 1.0))
    val safeRoll = atan2(-accel[0].toDouble(), accel[2].toDouble())
    return Triple(orient.magneticAzimuthDeg, MathUtils.radToDeg(safePitch), MathUtils.radToDeg(safeRoll))
}
