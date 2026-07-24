package io.github.iudah.face_rec_attendance.location

import android.content.Context
import android.util.Log
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import java.util.concurrent.Executors

object LocationManager {

  private lateinit var locationRequest: LocationRequest
  private lateinit var locationCallback: LocationCallback
  private lateinit var fusedLocClient: FusedLocationProviderClient

  private var initialized = false
  private val executor = Executors.newSingleThreadExecutor()

  /*init{

  }*/

  fun initialize(context: Context, onLocationUpdate: (Double, Double) -> Unit) {
    if (initialized) return

    fusedLocClient = LocationServices.getFusedLocationProviderClient(context)

    locationRequest =
      LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000L) // 10 sec
        .setMinUpdateIntervalMillis(5000L) // 5 sec
        .build()

    locationCallback =
      object : LocationCallback() {
        override fun onLocationResult(locResult: LocationResult) {
          locResult.lastLocation?.let { loc -> onLocationUpdate(loc.latitude, loc.longitude) }
        }
      }

    val locationSettingsRequest =
      LocationSettingsRequest.Builder().addLocationRequest(locationRequest).build()
    val client = LocationServices.getSettingsClient(context)
    client
      .checkLocationSettings(locationSettingsRequest)
      .addOnSuccessListener { Log.d("LocationSettings", "Location settings is valid") }
      .addOnFailureListener { e -> Log.d("LocationSettings", "Could not get location setting: $e") }

    initialized = true
    Log.d("LocMgr", "Initialized")
  }

  private var isUpdating = false

  fun startLiveLocation() {
    require(initialized) { "LocationManager not initialized yet, call initialize() first." }
    if (isUpdating) return
    fusedLocClient
      .requestLocationUpdates(locationRequest, executor, locationCallback)
      .addOnSuccessListener {
        isUpdating = true
        Log.d("Location", "Location updating")
      }
      .addOnFailureListener { e -> Log.d("Location", "Started update: $e") }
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
}
