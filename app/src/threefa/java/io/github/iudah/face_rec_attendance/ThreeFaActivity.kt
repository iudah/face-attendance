package io.github.iudah.face_rec_attendance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.iudah.face_rec_attendance.ble.BleCard
import io.github.iudah.face_rec_attendance.location.LocationCard
import io.github.iudah.face_rec_attendance.ui.AttendanceAction
import io.github.iudah.face_rec_attendance.ui.theme.AppTheme

class ThreeFaActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent {
      AppTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          AttendanceAction { onSignInButtonReady ->
            var locationReady by remember { mutableStateOf(false) }
            var bleReady by remember { mutableStateOf(false) }
            var cameraReady by remember { mutableStateOf(true) }

            if (locationReady && bleReady && cameraReady) onSignInButtonReady()

            LocationCard(onLocationReady = { locationReady = it })
            BleCard(onBleReady = { bleReady = it })
            // CameraCard(onCameraReady = { cameraReady = it })
          }
        }
      }
    }
  }
}
