package io.github.iudah.face_rec_attendance.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.iudah.face_rec_attendance.camera.CameraPreview
import io.github.iudah.face_rec_attendance.session.SessionManager

object LecturerScreenState {
  var courseCode = ""
  var description = ""
  var startCamera = false
  var isEnding = false
  var isStarting = false
  var sessionStarted = false
  var sessionId: String? = null
  var error: String? = null

  fun reset() {
    courseCode = ""
    description = ""
    startCamera = false
    isEnding = false
    isStarting = false
    sessionStarted = false
    sessionId = null
    error = null
  }
}

@Composable
fun LecturerScreen(
  sessionManager: SessionManager,
  lecturerId: String,
  onNavigateToReconciliation: (/*sessionId*/ String) -> Unit = {},
  onNavigateToReports: (/*sessionId*/ String) -> Unit = {},
  isFaceRecAttApp: Boolean = false,
  modifier: Modifier = Modifier,
) {
  var courseCode by remember { mutableStateOf(LecturerScreenState.courseCode) }
  var description by remember { mutableStateOf(LecturerScreenState.description) }
  var startCamera by remember { mutableStateOf(LecturerScreenState.startCamera) }
  var isEnding by remember { mutableStateOf(LecturerScreenState.isEnding) }
  var isStarting by remember { mutableStateOf(LecturerScreenState.isStarting) }
  var sessionStarted by remember { mutableStateOf(LecturerScreenState.sessionStarted) }
  var sessionId by remember { mutableStateOf<String?>(LecturerScreenState.sessionId) }
  var error by remember { mutableStateOf<String?>(LecturerScreenState.error) }
  var showSessionList by remember { mutableStateOf(false) }

  fun storeState() {
    LecturerScreenState.courseCode = courseCode
    LecturerScreenState.description = description
    LecturerScreenState.startCamera = startCamera
    LecturerScreenState.isEnding = isEnding
    LecturerScreenState.isStarting = isStarting
    LecturerScreenState.sessionStarted = sessionStarted
    LecturerScreenState.sessionId = sessionId
    LecturerScreenState.error = error
  }

  when {
    !startCamera && !showSessionList ->
      Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        OutlinedTextField(
          value = courseCode,
          onValueChange = { courseCode = it },
          label = { Text("Course Code") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Session Description") },
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = {
            isStarting = true
            sessionManager.createSession(
              lecturerId,
              courseCode,
              description,
              onSuccess = { id ->
                isStarting = false
                sessionStarted = true
                sessionId = id
                // startCamera = isFaceRecAttApp
              },
              onFailure = { e ->
                isStarting = false
                error = e.message
              },
            )
          },
          modifier = Modifier.fillMaxWidth(),
          enabled = !(isStarting || sessionStarted),
        ) {
          if (isStarting) CircularProgressIndicator(modifier = Modifier.size(20.dp))
          else Text("Start Session")
        }
        Button(onClick = { showSessionList = true }, enabled = !(isStarting || sessionStarted)) {
          if (isStarting) CircularProgressIndicator(modifier = Modifier.size(20.dp))
          else Text("Fetch Sessions")
        }
        error?.let { Text("Error: $it", color = Color.Red) }

        if (isFaceRecAttApp && sessionStarted) {
          Button(onClick = { startCamera = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Open Camera feed")
          }
        }
        if (sessionStarted) {
          sessionId?.let { id ->
            Text("Session: $id", color = Color.Green)

            Button(
              onClick = {
                storeState()
                onNavigateToReconciliation(id)
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Reconcile Attendance")
            }
            Button(
              onClick = {
                storeState()
                onNavigateToReports(id)
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("View Reports")
            }

            Button(
              onClick = {
                isEnding = true
                sessionManager.endSession(
                  id,
                  onSuccess = {
                    sessionStarted = false
                    sessionId = null
                    startCamera = false
                    isStarting = false
                    isEnding = false
                    LecturerScreenState.reset()
                  },
                  onFailure = { e ->
                    error = e.message
                    isEnding = false
                  },
                )
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              if (isEnding) CircularProgressIndicator(modifier = Modifier.size(20.dp))
              else Text("End Session")
            }
          }
        }
      }

    !startCamera && showSessionList ->
      SessionListScreen(
        studentId = lecturerId,
        sessionManager = sessionManager,
        onSessionSelected = { session ->
          isStarting = false
          sessionStarted = true
          sessionId = session.docId
          courseCode = session.courseCode
          // description = session.description
          showSessionList = false
        },
        showLocation = false,
      )

    else ->
      if (isFaceRecAttApp) {
        CameraPreview(isActiveCamera = true)
        Button(onClick = { startCamera = false }) { Text("Stop Camera") }
      }
  }
}
