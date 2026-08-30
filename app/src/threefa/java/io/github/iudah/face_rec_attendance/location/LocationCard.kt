package io.github.iudah.face_rec_attendance.location

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.iudah.face_rec_attendance.BuildConfig
import io.github.iudah.face_rec_attendance.ui.ActionCard
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun LocationCard(
  targetLon: Double = 0.0,
  targetLat: Double = 0.0,
  onLocationReady: (Boolean) -> Unit,
  isLecturer: Boolean = false,
) {
  // Local state (per card)
  var status by remember { mutableStateOf("Initializing...") }
  var isReady by remember { mutableStateOf(false) }
  var isError by remember { mutableStateOf(false) }
  var detail by remember { mutableStateOf<String?>(null) }
  var retryAction by remember { mutableStateOf<(() -> Unit)?>(null) }

  val context = LocalContext.current
  var retryCounter by remember { mutableStateOf(0) }
  var gpsDeviceOn by remember { mutableStateOf(false) }
  var gpsTimedOut by remember { mutableStateOf(false) }
  var awaitingGpsFix by remember { mutableStateOf(true) }

  var radius by remember { mutableStateOf(20.0) }

  val permissionLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
      isGranted ->
      if (isGranted) {
        isError = false
        retryCounter++
      }
    }
  val locationResolutionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        isError = false
        retryCounter++
      }
    }

  LaunchedEffect(retryCounter) {
    // Check Location permission
    val locationPermissionGranted = LocationManager.checkLocationPermission(context)
    if (!locationPermissionGranted) {
      isError = true
      status = "Location permission not granted."
      permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
      return@LaunchedEffect
    }

    LocationManager.initialize(context)

    // Check GPS device being on
    val gpsDeviceIsOn = LocationManager.checkLocationSettings(context)
    if (!gpsDeviceOn && !LocationManager.gpsDeviceOn()) {
      isError = true
      status = "GPS device not turned on."
      retryAction = {
        LocationManager.getGPSResolutionIntentSender()?.let {
          locationResolutionLauncher.launch(IntentSenderRequest.Builder(it).build())
        }
      }
      return@LaunchedEffect
    }

    if (!LocationManager.startLiveLocation()) {
      isError = true
      status = "Failed to start location."
      return@LaunchedEffect
    }

    // Show "acquiring signal" message
    status = "GPS acquiring signal…"
    awaitingGpsFix = true

    val GPS_TIMEOUT = 30_000L
    val ready = withTimeoutOrNull(GPS_TIMEOUT) { LocationManager.awaitLocationReady() }

    awaitingGpsFix = false

    when {
      ready == null -> { // TIMEOUT
        isError = true
        status = "GPS signal timed out. Please move to an open area."
        gpsTimedOut = true
        retryAction = {
          // Reset and try again
          isError = false
          gpsTimedOut = false
          retryCounter++
        }
        // Optionally stop location updates to save battery
        // LocationManager.stopLiveLocation()
        return@LaunchedEffect
      }
      ready == true -> {
        status = "GPS ready."
        // Continue with location checks (mock, range, etc.)
      }
      else -> { // Should not happen, but handle false
        isError = true
        status = "Unexpected error acquiring location."
        return@LaunchedEffect
      }
    }

    retryAction = {}
    if (!isError && !awaitingGpsFix && !gpsTimedOut) {
      LocationManager.isMock()?.also { locationIsMock ->
        if (locationIsMock) {
          isError = true
          status = "You are using a mock location provider. Turn off and restart."
        }
      }
        ?: run {
          isError = true
          status = "Unknown error: Restart the App."
        }

      val location = LocationManager.getFilteredLocation()

      if (location == null) {
        isError = true
        status = "Location is unavailable. Restart app."
      } else {
        val (lon, lat) = location
        status = "Your Coordinates are longitude $lon, latitude $lat"
        val inRange = LocationManager.isWithinRange(targetLon, targetLat, radius)
        if (!isLecturer && !inRange && !BuildConfig.BYPASS_LOCATION_REQUIREMENT) {
          isError = true
          status = "You are far from class. Return and try again."
          retryAction = {
            isError = false
            awaitingGpsFix = true
            gpsTimedOut = false
            retryCounter++
          }
        }
      }
    }

    if (!isError) {
      isReady = true
      retryAction = null
      onLocationReady(true)
    }
  }

  ActionCard(
    title = "Location",
    status = status,
    isReady = isReady,
    isError = isError,
    detail = detail,
    onRetry = retryAction,
  ) {}
}
