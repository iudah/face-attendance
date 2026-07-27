package io.github.iudah.face_rec_attendance.ui

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.os.Bundle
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
import io.github.iudah.face_rec_attendance.BuildConfig
import io.github.iudah.face_rec_attendance.location.LocationManager
import io.github.iudah.face_rec_attendance.ui.theme.AppTheme
import io.github.iudah.face_rec_attendance.utils.haversineDistance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class ThreeFAActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent {
      AppTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          ThreeFAScreen()
        }
      }
    }
  }
}

@Composable
fun ThreeFAScreen(modifier: Modifier = Modifier.fillMaxSize()) {
  val GPS_TIMEOUT = 15000L
  val context = LocalContext.current
  var filteredLat by remember { mutableStateOf(0.0) }
  var filteredLon by remember { mutableStateOf(0.0) }
  val filterAlpha = 0.8
  var numDataPoints by remember { mutableStateOf(0) }
  var hasFirstFix by remember { mutableStateOf(false) }
  var gpsTimedOut by remember { mutableStateOf(false) }
  var locationIsMock by remember { mutableStateOf(false) }

  var originLat by remember { mutableStateOf(0.0) }
  var originLon by remember { mutableStateOf(0.0) }
  var distanceToOrigin by remember { mutableStateOf(0.0) }
  var withinRange by remember { mutableStateOf(false) }
  var originSet by remember { mutableStateOf(false) }
  var gpsIsOn by remember { mutableStateOf(false) }
  var gpsResolutionSender by remember { mutableStateOf<PendingIntent?>(null) }

  var hasLocationPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
      isGranted ->
      hasLocationPermission = isGranted
    }
  val locationResolutionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        gpsIsOn = true
      }
    }

  LaunchedEffect(Unit) {
    if (!hasLocationPermission) {
      permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val gotFirstFixBeforeTimeout: Boolean? =
      withTimeoutOrNull(GPS_TIMEOUT) {
        snapshotFlow { hasFirstFix }.first { it == true }
        true
      }

    gotFirstFixBeforeTimeout?.let { timedOut ->
      if (timedOut) {
        gpsTimedOut = true
        LocationManager.stopLiveLocation()
      }
    }
  }

  LaunchedEffect(hasLocationPermission) {
    if (hasLocationPermission) {
      LocationManager.initialize(
        context,
        onGPSReady = { gpsIsOn = true },
        onGPSRequired = { sender -> gpsResolutionSender = sender },
      ) { latitude, longitude, isMockLocation ->
        filteredLat = filterAlpha * filteredLat + (1 - filterAlpha) * latitude
        filteredLon = filterAlpha * filteredLon + (1 - filterAlpha) * longitude

        locationIsMock = isMockLocation

        numDataPoints++

        if (!hasFirstFix) {
          filteredLat = latitude
          filteredLon = longitude

          hasFirstFix = true
        }

        if (!BuildConfig.TEST_GPS_ORIGIN) {

          if (numDataPoints > 80) {
            LocationManager.stopLiveLocation()
          }
        } else {
          if (originSet) {
            distanceToOrigin =
              haversineDistance(
                lat1 = filteredLat,
                lon1 = filteredLon,
                lat2 = originLat,
                lon2 = originLon,
              )
            withinRange = distanceToOrigin < 10 // 10 m radius
          } else {
            originLat = latitude
            originLon = longitude
            originSet = true
          }
        }
      }
    }
  }

  // LaunchedEffect(gpsIsOn) {
  if (gpsIsOn) LocationManager.startLiveLocation()
  // }

  DisposableEffect(Unit) {
    onDispose {
      if (hasLocationPermission) {
        gpsIsOn = false
        LocationManager.stopLiveLocation()
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    when {
      !hasLocationPermission ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
          Column(
            modifier = Modifier.padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text("Location permission required.", modifier = Modifier.padding(bottom = 16.dp))
            Button(
              onClick = { permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
            ) {
              Text("Tap to retry")
            }
          }
        }

      !gpsIsOn ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
          Column(
            modifier = Modifier.padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text("GPS is required.", modifier = Modifier.padding(bottom = 16.dp))
            Button(
              onClick = {
                gpsResolutionSender?.let {
                  locationResolutionLauncher.launch(IntentSenderRequest.Builder(it).build())
                }
              }
            ) {
              Text("Tap to retry")
            }
          }
        }

      else -> {
        Column(
          modifier = Modifier.fillMaxSize(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          when {
            hasFirstFix && !gpsTimedOut -> {
              Text("Location tracking")
              Text("O.Lat: $originLat")
              Text("O.Lon: $originLon")
              Text("Lat: $filteredLat")
              Text("Lon: $filteredLon")
              Text("Samples: $numDataPoints")
              if (BuildConfig.TEST_GPS_ORIGIN) {
                Text("Distance to origin: $distanceToOrigin m")
                Text(if (withinRange) "Within range" else "Out of range")
              } else {
                Text("Samples: $numDataPoints / 80")
              }
            }
            !hasFirstFix && gpsTimedOut -> Text("GPS timed out. Please, restart app to retry.")
            else -> Text("Waiting for GPS ...")
          }
        }
      }
    }
  }
}
