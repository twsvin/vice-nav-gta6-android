package com.vicenav.gta6.data

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.WindowManager
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * High-reliability GPS + Lifecycle-Aware Multi-Tier Compass Heading Tracker:
 * - Tier 1: TYPE_ROTATION_VECTOR (gyro + mag + accel fusion)
 * - Tier 2: TYPE_GEOMAGNETIC_ROTATION_VECTOR (accel + mag HAL fusion)
 * - Tier 3: TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD universal fallback
 *
 * Features:
 * - Foreground/background lifecycle control via startCompass() / stopCompass()
 * - Gimbal-lock-free 3D heading projection (flat, angled, upright car mount, or forward tilt)
 * - Display rotation compensation (portrait / landscape) + GeomagneticField True North declination
 * - Shortest-arc 0°/360° wrap-around smoothing for jitter-free stationary rotation
 */
class LocationHeadingTracker(
    private val context: Context,
    private val onLocationUpdate: (LatLng, Int, Float?) -> Unit,
    private val onCompassUpdate: (Float) -> Unit
) : SensorEventListener {

    private enum class CompassTier { NONE, ROTATION_VECTOR, GEOMAGNETIC_ROTATION, ACCEL_MAG }

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val geoRotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private var isTrackingLocation = false
    private var isCompassRunning = false
    private var activeTier = CompassTier.NONE
    private var receivedValidHeadingInTier = false

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val truncatedRotationVector = FloatArray(4)
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    private var magneticDeclinationDeg = 0f
    private var smoothedAzimuth = 0f
    private var initializedAzimuth = false
    private var lastEmittedAzimuth = -999f
    private var lastEmitTimeMs = 0L

    private val tierFallbackRunnable = Runnable {
        if (!isCompassRunning || receivedValidHeadingInTier) return@Runnable
        when (activeTier) {
            CompassTier.ROTATION_VECTOR -> {
                if (geoRotationSensor != null) {
                    registerTier(CompassTier.GEOMAGNETIC_ROTATION)
                } else {
                    registerTier(CompassTier.ACCEL_MAG)
                }
            }
            CompassTier.GEOMAGNETIC_ROTATION -> {
                registerTier(CompassTier.ACCEL_MAG)
            }
            else -> Unit
        }
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            val latLng = LatLng(loc.latitude, loc.longitude)
            updateMagneticDeclination(latLng)
            val speedKmh = (loc.speed * 3.6f).roundToInt().coerceAtLeast(0)
            val gpsBearing = if (loc.hasBearing() && loc.speed > 3.5f) loc.bearing else null
            onLocationUpdate(latLng, speedKmh, gpsBearing)
        }
    }

    fun updateMagneticDeclination(latLng: LatLng) {
        runCatching {
            val field = GeomagneticField(
                latLng.latitude.toFloat(),
                latLng.longitude.toFloat(),
                20f,
                System.currentTimeMillis()
            )
            magneticDeclinationDeg = field.declination
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (isTrackingLocation) return
        isTrackingLocation = true

        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                val latLng = LatLng(loc.latitude, loc.longitude)
                updateMagneticDeclination(latLng)
                onLocationUpdate(latLng, 0, null)
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 500L)
            .setMinUpdateIntervalMillis(300L)
            .build()

        fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
    }

    fun startCompass() {
        if (isCompassRunning) return
        isCompassRunning = true
        lastEmittedAzimuth = -999f
        lastEmitTimeMs = 0L

        when {
            rotationSensor != null -> registerTier(CompassTier.ROTATION_VECTOR)
            geoRotationSensor != null -> registerTier(CompassTier.GEOMAGNETIC_ROTATION)
            else -> registerTier(CompassTier.ACCEL_MAG)
        }
    }

    fun stopCompass() {
        if (!isCompassRunning) return
        isCompassRunning = false
        activeTier = CompassTier.NONE
        receivedValidHeadingInTier = false
        mainHandler.removeCallbacks(tierFallbackRunnable)
        sensorManager.unregisterListener(this)
    }

    private fun registerTier(tier: CompassTier) {
        mainHandler.removeCallbacks(tierFallbackRunnable)
        sensorManager.unregisterListener(this)
        activeTier = tier
        receivedValidHeadingInTier = false
        hasGravity = false
        hasGeomagnetic = false

        when (tier) {
            CompassTier.ROTATION_VECTOR -> {
                rotationSensor?.let {
                    sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
                    mainHandler.postDelayed(tierFallbackRunnable, 1000L)
                } ?: registerTier(CompassTier.GEOMAGNETIC_ROTATION)
            }
            CompassTier.GEOMAGNETIC_ROTATION -> {
                geoRotationSensor?.let {
                    sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
                    mainHandler.postDelayed(tierFallbackRunnable, 1000L)
                } ?: registerTier(CompassTier.ACCEL_MAG)
            }
            CompassTier.ACCEL_MAG -> {
                accelSensor?.let {
                    sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
                }
                magSensor?.let {
                    sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
                }
            }
            CompassTier.NONE -> Unit
        }
    }

    fun stopAll() {
        if (isTrackingLocation) {
            fusedClient.removeLocationUpdates(locationCallback)
            isTrackingLocation = false
        }
        stopCompass()
    }

    @Suppress("DEPRECATION")
    private fun currentDisplayRotation(): Int {
        return try {
            windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
        } catch (_: Exception) {
            Surface.ROTATION_0
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!isCompassRunning) return
        var validMatrix = false

        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                val vals = event.values
                if (vals.size < 3) return
                val hasSignal = abs(vals[0]) > 1e-5f || abs(vals[1]) > 1e-5f || abs(vals[2]) > 1e-5f ||
                    (vals.size >= 4 && abs(vals[3]) > 1e-5f)
                if (!hasSignal) return
                if (vals.size > 4) {
                    System.arraycopy(vals, 0, truncatedRotationVector, 0, 4)
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, truncatedRotationVector)
                } else {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, vals)
                }
                validMatrix = true
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val a = 0.22f
                if (!hasGravity) {
                    System.arraycopy(event.values, 0, gravity, 0, 3)
                    hasGravity = true
                } else {
                    for (i in 0..2) gravity[i] = gravity[i] + a * (event.values[i] - gravity[i])
                }
                if (hasGeomagnetic) {
                    validMatrix = SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                val a = 0.22f
                if (!hasGeomagnetic) {
                    System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                    hasGeomagnetic = true
                } else {
                    for (i in 0..2) geomagnetic[i] = geomagnetic[i] + a * (event.values[i] - geomagnetic[i])
                }
                if (hasGravity) {
                    validMatrix = SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                }
            }
        }

        if (!validMatrix) return

        // Compensate for current screen rotation (portrait / landscape)
        val matrix = when (currentDisplayRotation()) {
            Surface.ROTATION_90 -> {
                if (SensorManager.remapCoordinateSystem(
                        rotationMatrix, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remappedMatrix
                    )
                ) remappedMatrix else rotationMatrix
            }
            Surface.ROTATION_180 -> {
                if (SensorManager.remapCoordinateSystem(
                        rotationMatrix, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remappedMatrix
                    )
                ) remappedMatrix else rotationMatrix
            }
            Surface.ROTATION_270 -> {
                if (SensorManager.remapCoordinateSystem(
                        rotationMatrix, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remappedMatrix
                    )
                ) remappedMatrix else rotationMatrix
            }
            else -> rotationMatrix
        }

        // Gimbal-lock-free 3D heading projection:
        // Blend screen +Y (top edge when flat) and -Z (rear camera when upright) onto horizontal ENU plane.
        // Using non-negative weights prevents 180° flips when leaning phone slightly past vertical.
        var flatWeight = matrix[8].coerceAtLeast(0f)
        var uprightWeight = matrix[7].coerceAtLeast(0f)
        if (flatWeight + uprightWeight < 0.05f) {
            flatWeight = abs(matrix[8])
            uprightWeight = abs(matrix[7])
        }
        val east = matrix[1] * flatWeight - matrix[2] * uprightWeight
        val north = matrix[4] * flatWeight - matrix[5] * uprightWeight

        if (abs(east) < 1e-4f && abs(north) < 1e-4f) return

        receivedValidHeadingInTier = true

        val magneticAzimuth = ((Math.toDegrees(atan2(east.toDouble(), north.toDouble())) + 360.0) % 360.0).toFloat()
        val trueAzimuth = ((magneticAzimuth + magneticDeclinationDeg) % 360f + 360f) % 360f

        if (!initializedAzimuth) {
            smoothedAzimuth = trueAzimuth
            initializedAzimuth = true
        } else {
            val diff = (((trueAzimuth - smoothedAzimuth) % 360f + 540f) % 360f) - 180f
            smoothedAzimuth = ((smoothedAzimuth + diff * 0.28f) % 360f + 360f) % 360f
        }

        val now = System.currentTimeMillis()
        var emitDiff = abs(smoothedAzimuth - lastEmittedAzimuth)
        if (emitDiff > 180f) emitDiff = 360f - emitDiff
        if (lastEmittedAzimuth < 0f || (emitDiff >= 0.4f && (now - lastEmitTimeMs) >= 25L)) {
            lastEmittedAzimuth = smoothedAzimuth
            lastEmitTimeMs = now
            onCompassUpdate(smoothedAzimuth)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
