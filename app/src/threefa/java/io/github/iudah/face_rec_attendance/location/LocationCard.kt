package io.github.iudah.face_rec_attendance.location

/*
import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.iudah.face_rec_attendance.location.LocationManager
import io.github.iudah.face_rec_attendance.ui.theme.AppTheme
import kotlinx.coroutines.flow.first
*/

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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import io.github.iudah.face_rec_attendance.ui.ActionCard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun LocationCard(onLocationReady: (Boolean) -> Unit) {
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
  var awaitingGpsFix by remember { mutableStateOf(false) }

  var targetLon by remember {
    // Todo: Fetch from fb
    mutableStateOf(0.0)
  }
  var targetLat by remember {
    // Todo: Fetch from fb
    mutableStateOf(0.0)
  }
  var radius by remember {
    // Todo: Fetch from fb
    mutableStateOf(0.0)
  }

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

    awaitingGpsFix = LocationManager.startLiveLocation()
    if (!awaitingGpsFix) {
      isError = true
      status = "Failed to start location."
      return@LaunchedEffect
    }

    if (awaitingGpsFix) {
      status = "GPS acquiring signal."
      val GPS_TIMEOUT = 15000L
      val ready: Boolean =
        withTimeoutOrNull(GPS_TIMEOUT) {
          snapshotFlow { LocationManager.locationReady() }.first { it }
          true
        } ?: false

      if (ready) {
        status = "GPS ready."
        awaitingGpsFix = false
        gpsTimedOut = false
      } else {
        // If we exited the snapshotFlow because of timeout
        awaitingGpsFix = false
        gpsTimedOut = true

        isError = true
        status = "GPS timed out."
        retryAction = {
          isError = false
          awaitingGpsFix = true
          gpsTimedOut = false
          retryCounter++
        }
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
        if (!inRange && false) { // Bypass the location requirement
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
