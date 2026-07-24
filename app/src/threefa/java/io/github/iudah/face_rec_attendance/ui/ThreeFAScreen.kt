package io.github.iudah.face_rec_attendance.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.iudah.face_rec_attendance.location.LocationManager

@Composable
fun ThreeFAScreen(modifier: Modifier = Modifier.fillMaxSize()) {
  val context = LocalContext.current
  var filteredLat by remember { mutableStateOf(0.0) }
  var filteredLon by remember { mutableStateOf(0.0) }
  val filterAlpha = 0.8
  var numDataPoints by remember { mutableStateOf(0) }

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

  LaunchedEffect(Unit) {
    if (!hasLocationPermission) {
      permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    if (!hasLocationPermission) {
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
    }
  }

  LaunchedEffect(Unit) {
    if (hasLocationPermission) {
      LocationManager.initialize(context) { latitude, longitude ->
        filteredLat = filterAlpha * filteredLat + (1 - filterAlpha) * latitude
        filteredLon = filterAlpha * filteredLon + (1 - filterAlpha) * longitude
        numDataPoints++
        if (numDataPoints > 80) {
          LocationManager.stopLiveLocation()
        }
      }
      LocationManager.startLiveLocation()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      if (hasLocationPermission) {
        LocationManager.stopLiveLocation()
      }
    }
  }
}
