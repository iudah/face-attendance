package io.github.iudah.face_rec_attendance.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.iudah.face_rec_attendance.BuildConfig
import io.github.iudah.face_rec_attendance.camera.VerifyFaceScreen
import io.github.iudah.face_rec_attendance.firebase.AttendanceSession
import io.github.iudah.face_rec_attendance.firebase.FaceEmbeddingData
import io.github.iudah.face_rec_attendance.session.SessionManager

@Composable
fun StudentAttendanceFlow(
  studentId: String,
  sessionManager: SessionManager,
  storedEmbData: FaceEmbeddingData? = null, // only used in 3FA
  threeFaSensorsScreen: @Composable (session: AttendanceSession, onReady: () -> Unit) -> Unit =
    { session, onReady ->
    },
  onAttendanceMarked: () -> Unit = {},
  modifier: Modifier = Modifier,
  showLocation: Boolean = false,
) {
  var selectedSession by remember { mutableStateOf<AttendanceSession?>(null) }
  var showSensorsCheck by remember { mutableStateOf(false) }
  var showVerifyFace by remember { mutableStateOf(false) }
  var faceVerified by remember { mutableStateOf(false) }
  var isMarking by remember { mutableStateOf(false) }

  // Show session list
  if (selectedSession == null) {
    SessionListScreen(
      studentId = studentId,
      sessionManager = sessionManager,
      onSessionSelected = { session ->
        selectedSession = session
        // If 3FA, go to sensors check
        if (storedEmbData != null) {
          showSensorsCheck = true
        }
      },
      showLocation = showLocation,
    )
    return
  }

  // 3FA Sensors Check
  if (showSensorsCheck) {
    threeFaSensorsScreen(
      selectedSession!!,
      /*onReady =*/ {
        showSensorsCheck = false
        showVerifyFace = true
      },
    )
    return
  }

  if (BuildConfig.SKIP_FACE_REG) {
    showVerifyFace = false
    faceVerified = true
  }

  // 3FA Face Verification
  if (showVerifyFace && storedEmbData != null) {
    VerifyFaceScreen(
      storedEmbData = storedEmbData,
      onFaceVerified = {
        showVerifyFace = false
        faceVerified = true
      },
    )
    return
  }

  // Mark Attendance
  if (faceVerified || storedEmbData == null) {
    LaunchedEffect(faceVerified, selectedSession) {
      isMarking = true
      selectedSession?.let { session ->
        sessionManager.markAttendance(
          studentId,
          session.docId,
          onSuccess = {
            isMarking = false
            onAttendanceMarked()
          },
          onFailure = { e ->
            isMarking = false
            // Show error
          },
        )
      }
    }
    // Show loading indicator
    if (isMarking)
      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        CircularProgressIndicator()
        Text("Marking attendance...", modifier = Modifier.padding(top = 16.dp))
      }
    return
  }
}
