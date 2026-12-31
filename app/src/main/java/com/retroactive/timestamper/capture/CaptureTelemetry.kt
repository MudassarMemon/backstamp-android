package com.retroactive.timestamper.capture

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.view.Surface
import androidx.core.content.ContextCompat
import com.retroactive.timestamper.domain.CompassMath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CaptureFix(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val compassDegrees: Double? = null,
    val locationAccuracyMeters: Float? = null,
)

class CaptureTelemetry(private val context: Context) : SensorEventListener, LocationListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _fix = MutableStateFlow(CaptureFix())
    val fix: StateFlow<CaptureFix> = _fix.asStateFlow()

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false
    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private var displayRotation: Int = Surface.ROTATION_0
    private var frontCamera: Boolean = false
    private var smoothedHeading: Double? = null

    fun start() {
        startSensors()
        startLocation()
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {
        }
    }

    fun snapshot(): CaptureFix = _fix.value

    fun setDisplayRotation(rotation: Int) {
        displayRotation = rotation
    }

    fun setFrontCamera(front: Boolean) {
        if (frontCamera != front) {
            frontCamera = front
            smoothedHeading = null
        }
    }

    private fun startSensors() {
        val rotation = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotation != null) {
            sensorManager.registerListener(this, rotation, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
            sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocation() {
        if (!hasLocationPermission()) return
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        providers.forEach { provider ->
            try {
                if (locationManager.isProviderEnabled(provider)) {
                    locationManager.getLastKnownLocation(provider)?.let { publishLocation(it) }
                    locationManager.requestLocationUpdates(provider, 1000L, 0f, this, Looper.getMainLooper())
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                publishAzimuth()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                hasGravity = true
                fuseAccelMag()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                hasGeomagnetic = true
                fuseAccelMag()
            }
        }
    }

    private fun fuseAccelMag() {
        if (!hasGravity || !hasGeomagnetic) return
        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
            publishAzimuth()
        }
    }

    private fun publishAzimuth() {
        SensorManager.getOrientation(rotationMatrix, orientation)
        val flat = CompassMath.isFlat(orientation[1])
        val axes = CompassMath.remapAxes(displayRotation, frontCamera, flat)
        val matrix = if (SensorManager.remapCoordinateSystem(rotationMatrix, axes.axisX, axes.axisY, remappedMatrix)) {
            remappedMatrix
        } else {
            rotationMatrix
        }
        SensorManager.getOrientation(matrix, orientation)
        val azimuthDeg = Math.toDegrees(orientation[0].toDouble())
        val smoothed = CompassMath.smooth(smoothedHeading, azimuthDeg)
        smoothedHeading = smoothed
        _fix.value = _fix.value.copy(compassDegrees = smoothed)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onLocationChanged(location: Location) {
        publishLocation(location)
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    override fun onProviderEnabled(provider: String) = Unit

    override fun onProviderDisabled(provider: String) = Unit

    private fun publishLocation(location: Location) {
        _fix.value = _fix.value.copy(
            latitude = location.latitude,
            longitude = location.longitude,
            locationAccuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
        )
    }
}
