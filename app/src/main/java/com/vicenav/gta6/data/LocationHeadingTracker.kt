package com.vicenav.gta6.data

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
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
 * High-reliability GPS + Multi-Tier Compass Heading Tracker:
 * - Tier 1: TYPE_ROTATION_VECTOR (gyro + mag + accel fusion)
 * - Tier 2: TYPE_GEOMAGNETIC_ROTATION_VECTOR
 * - Tier 3: TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD automatic fallback
 * Uses gimbal-lock-free 3D vector projection so compass stays silky & accurate
 * whether phone is held flat (0°), tilted in hand (45°), or vertical in a car holder (90°).
 */
class LocationHeadingTracker(
    context: Context,
    private val onLocationUpdate: (LatLng, Int, Float?) -> Unit,
    private val onCompassUpdate: (Float) -> Unit
) : SensorEventListener {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val geoRotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private var isTrackingLocation = false
    private var isCompassRunning = false
    private var usingFallbackAccelMag = false
    private var receivedRotationEvent = false

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    private var smoothedAzimuth = 0f
    private var initializedAzimuth = false
    private var lastEmittedAzimuth = -999f
    private var lastEmitTimeMs = 0L

    private val fallbackRunnable = Runnable {
        if (isCompassRunning && !receivedRotationEvent && !usingFallbackAccelMag) {
            registerAccelMagFallback()
        }
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            val latLng = LatLng(loc.latitude, loc.longitude)
            val speedKmh = (loc.speed * 3.6f).roundToInt().coerceAtLeast(0)
            val gpsBearing = if (loc.hasBearing() && loc.speed > 3.5f) loc.bearing else null
            onLocationUpdate(latLng, speedKmh, gpsBearing)
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (isTrackingLocation) return
        isTrackingLocation = true

        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                onLocationUpdate(LatLng(loc.latitude, loc.longitude), 0, null)
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 500L)
            .setMinUpdateIntervalMillis(300L)
            .build()

        fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        startCompass()
    }

    fun startCompass() {
        if (isCompassRunning) return
        isCompassRunning = true
        receivedRotationEvent = false
        usingFallbackAccelMag = false

        val primary = rotationSensor ?: geoRotationSensor
        if (primary != null) {
            sensorManager.registerListener(this, primary, SensorManager.SENSOR_DELAY_UI)
            // If primary virtual sensor doesn't fire within 1.5s on this device, auto-switch to Accel+Mag!
            mainHandler.removeCallbacks(fallbackRunnable)
            mainHandler.postDelayed(fallbackRunnable, 1500L)
        } else {
            registerAccelMagFallback()
        }
    }

    private fun registerAccelMagFallback() {
        usingFallbackAccelMag = true
        sensorManager.unregisterListener(this)
        accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        magSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stopAll() {
        if (isTrackingLocation) {
            fusedClient.removeLocationUpdates(locationCallback)
            isTrackingLocation = false
        }
        isCompassRunning = false
        mainHandler.removeCallbacks(fallbackRunnable)
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val rotationMatrix = FloatArray(9)
        var validMatrix = false

        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                receivedRotationEvent = true
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                validMatrix = true
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val a = 0.25f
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
                val a = 0.25f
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

        // Gimbal-lock-free 3D heading projection:
        // Blend device +Y (top edge, dominant when flat) and -Z (rear camera, dominant when upright)
        // onto horizontal World East-North plane.
        val flatWeight = abs(rotationMatrix[8])
        val uprightWeight = abs(rotationMatrix[7])
        val east = rotationMatrix[1] * flatWeight - rotationMatrix[2] * uprightWeight
        val north = rotationMatrix[4] * flatWeight - rotationMatrix[5] * uprightWeight

        if (abs(east) < 1e-4f && abs(north) < 1e-4f) return

        val rawAzimuth = ((Math.toDegrees(atan2(east.toDouble(), north.toDouble())) + 360.0) % 360.0).toFloat()

        if (!initializedAzimuth) {
            smoothedAzimuth = rawAzimuth
            initializedAzimuth = true
        } else {
            var diff = rawAzimuth - smoothedAzimuth
            if (diff > 180f) diff -= 360f
            if (diff < -180f) diff += 360f
            smoothedAzimuth = (smoothedAzimuth + diff * 0.24f + 360f) % 360f
        }

        val now = System.currentTimeMillis()
        var emitDiff = abs(smoothedAzimuth - lastEmittedAzimuth)
        if (emitDiff > 180f) emitDiff = 360f - emitDiff
        if (emitDiff >= 0.7f && (now - lastEmitTimeMs) >= 40L) {
            lastEmittedAzimuth = smoothedAzimuth
            lastEmitTimeMs = now
            onCompassUpdate(smoothedAzimuth)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
