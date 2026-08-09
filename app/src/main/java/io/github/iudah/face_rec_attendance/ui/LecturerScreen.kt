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

@Composable
fun LecturerScreen(
  sessionManager: SessionManager,
  lecturerId: String,
  onNavigateToReconciliation: (/*sessionUuid*/ String) -> Unit = {},
  onNavigateToReports: (/*sessionUuid*/ String) -> Unit = {},
  isFaceRecAttApp: Boolean = false,
  modifier: Modifier = Modifier,
) {
  var courseCode by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var startCamera by remember { mutableStateOf(false) }
  var isEnding by remember { mutableStateOf(false) }
  var isStarting by remember { mutableStateOf(false) }
  var sessionStarted by remember { mutableStateOf(false) }
  var sessionId by remember { mutableStateOf<String?>(null) }
  var error by remember { mutableStateOf<String?>(null) }

  when {
    !startCamera ->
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
              onClick = { onNavigateToReconciliation(id) },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Reconcile Attendance")
            }
            Button(onClick = { onNavigateToReports(id) }, modifier = Modifier.fillMaxWidth()) {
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
    else ->
      if (isFaceRecAttApp) {
        CameraPreview(isActiveCamera = true)
        Button(onClick = { startCamera = false }) { Text("Stop Camera") }
      }
  }
}
