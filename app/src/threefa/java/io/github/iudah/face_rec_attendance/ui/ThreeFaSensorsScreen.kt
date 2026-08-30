package io.github.iudah.face_rec_attendance.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.iudah.face_rec_attendance.ble.BleCard
import io.github.iudah.face_rec_attendance.firebase.AttendanceSession
import io.github.iudah.face_rec_attendance.location.LocationCard

@Composable
fun ThreeFaSensorsScreen(
  isLecturer: Boolean = true,
  onReady: () -> Unit,
  modifier: Modifier = Modifier,
  attendanceSession: AttendanceSession? = null,
) {
  var locationReady by remember { mutableStateOf(false) }
  var bleReady by remember { mutableStateOf(false) }

  AttendanceAction(
    signInButtonText = "Proceed",
    onSignInButtonClick = onReady,
    displayActionGroup = { onSignInButtonReady ->
      if (locationReady && bleReady) {
        onSignInButtonReady()
      }
      LocationCard(
        isLecturer = isLecturer,
        targetLat = attendanceSession?.location?.latitude ?: 0.0,
        targetLon = attendanceSession?.location?.longitude ?: 0.0,
        onLocationReady = { locationReady = it },
      )
      BleCard(isLecturer = isLecturer, onBleReady = { bleReady = it })
    },
  )
}
