package io.github.iudah.face_rec_attendance.location

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build.VERSION.SDK_INT
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.LocationSettingsStatusCodes
import com.google.android.gms.location.Priority
import io.github.iudah.face_rec_attendance.utils.haversineDistance
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine

object LocationManager {

  private const val GPS_UPDATING = "GPS fetching location."
  private const val GPS_FINISHED = "GPS finished fetching location."
  private const val GPS_MOCK_LOCATION = "GPS is using mock location."
  private const val GPS_DEVICE_OFF = "GPS device is off."
  private const val GPS_DEVICE_ON = "GPS device is on."
  private const val GPS_UNKNOWN = "GPS status is unknown."

  private lateinit var locationRequest: LocationRequest
  private lateinit var locationCallback: LocationCallback
  private lateinit var fusedLocClient: FusedLocationProviderClient
  private var gpsResolutionSender: PendingIntent? = null

  private var gpsReady = false
  private var hasLocationPermission = false
  private var isMockLocation = false
  private var hasFirstFix = false

  private var filteredLat = 0.0
  private var filteredLon = 0.0
  private var filterAlpha = 0.8
  private var numDataPoints = 0

  private var initialized = false
  private val executor = Executors.newSingleThreadExecutor()

  private lateinit var requestGPS: (PendingIntent) -> Unit

  private val _locReadyState = MutableStateFlow(false)
  val locReadyState: StateFlow<Boolean> = _locReadyState

  private fun onLocStateChanged() {
    val ready = locationReady()
    if (_locReadyState.value == ready) return
    _locReadyState.value = ready
  }

  private fun setGPSReady(isReady: Boolean) {
    gpsReady = isReady
    onLocStateChanged()
  }

  fun gpsDeviceOn(): Boolean = gpsReady == true

  fun isMock(): Boolean? {
    if (!hasFirstFix) return null
    return isMockLocation
  }

  fun checkLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED

  fun getGPSResolutionIntentSender(): PendingIntent? = gpsResolutionSender

  suspend fun checkLocationSettings(context: Context): Boolean {
    val locationSettingsRequest =
      LocationSettingsRequest.Builder().addLocationRequest(locationRequest).build()

    return suspendCancellableCoroutine { continuation ->
      LocationServices.getSettingsClient(context)
        .checkLocationSettings(locationSettingsRequest)
        .addOnSuccessListener {
          setGPSReady(true)
          continuation.resume(true) { false }
          Log.d("LocationSettings", "Location settings is valid")
        }
        .addOnFailureListener { e ->
          if (
            e is ApiException && e.statusCode == LocationSettingsStatusCodes.RESOLUTION_REQUIRED
          ) {
            e.status?.resolution?.let { resolutionSender ->
              gpsResolutionSender = resolutionSender
              continuation.resume(false) { false }
            }
            Log.d("LocMgr", "Status exception: $e")
          } else Log.d("LocationSettings", "Could not get location setting: $e")
        }
    }
  }

  fun onLocationUpdate(latitude: Double, longitude: Double) {
    filteredLat = filterAlpha * filteredLat + (1 - filterAlpha) * latitude
    filteredLon = filterAlpha * filteredLon + (1 - filterAlpha) * longitude

    numDataPoints++

    if (!hasFirstFix) {
      filteredLat = latitude
      filteredLon = longitude

      onLocStateChanged()

      hasFirstFix = true
    }

    if (numDataPoints > 80) {
      LocationManager.stopLiveLocation()
    }
  }

  fun initialize(context: Context): Boolean {
    Log.d("LocMgr", "initing")
    if (initialized) return true

    fusedLocClient = LocationServices.getFusedLocationProviderClient(context)

    locationRequest =
      LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L) // 3 sec
        .setMinUpdateIntervalMillis(3000L) // 1 sec
        .build()

    locationCallback =
      object : LocationCallback() {
        override fun onLocationResult(locResult: LocationResult) {
          locResult.lastLocation?.let { loc ->
            isMockLocation = if (SDK_INT >= 31) loc.isMock() else loc.isFromMockProvider()

            onLocationUpdate(loc.latitude, loc.longitude)
          }
        }
      }

    onLocStateChanged()

    initialized = true
    Log.d("LocMgr", "Initialized")
    return initialized
  }

  private var isUpdating = false

  fun startLiveLocation(): Boolean {
    require(initialized) { "LocationManager not initialized yet, call initialize() first." }
    if (isUpdating) return true

    if (!gpsReady) {
      return false
    }

    onLocStateChanged()

    fusedLocClient
      .requestLocationUpdates(locationRequest, executor, locationCallback)
      .addOnSuccessListener {
        isUpdating = true
        Log.d("Location", "Location updating")
      }
      .addOnFailureListener { e -> Log.d("Location", "Started update: $e") }
    return true
  }

  fun stopLiveLocation() {
    require(initialized) { "LocationManager not initialized yet." }
    if (!isUpdating) return

    fusedLocClient
      .removeLocationUpdates(locationCallback)
      .addOnSuccessListener {
        isUpdating = false
        Log.d("Location", "Location stopped updating")
      }
      .addOnFailureListener { e -> Log.d("Location", "Failed to stop update: $e") }
  }

  fun locationReady(): Boolean {
    return initialized && (gpsReady) && numDataPoints > 1
  }

  fun getFilteredLocation(): Pair<Double, Double>? {
    if (locationReady()) return Pair(filteredLon, filteredLat)
    return null
  }

  fun isWithinRange(targetLon: Double, targetLat: Double, radius: Double): Boolean {
    if (!locationReady()) return false

    val distanceToOrigin =
      haversineDistance(lat1 = filteredLat, lon1 = filteredLon, lat2 = targetLat, lon2 = targetLon)
    return distanceToOrigin < radius // 10 m radius
  }
}
