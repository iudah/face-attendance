package io.github.iudah.face_rec_attendance.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.iudah.face_rec_attendance.BuildConfig
import io.github.iudah.face_rec_attendance.firebase.FaceEmbeddingData
import io.github.iudah.face_rec_attendance.firebase.FirebaseConn
import io.github.iudah.face_rec_attendance.session.SessionManager

@Composable
fun StudentCommonScreen(studentId: String, sessionManager: SessionManager) {
  // Fetch stored embeddings first
  var embData by remember { mutableStateOf<FaceEmbeddingData?>(null) }
  var fetching by remember { mutableStateOf(true) }
  LaunchedEffect(Unit) {
    FirebaseConn.fetchFaceEmbeddings(
      studentId,
      onSuccess = { data ->
        embData = data
        fetching = false
      },
      onFailure = {
        fetching = false
        if (BuildConfig.SKIP_FACE_REG) {
          embData = FaceEmbeddingData(studentId = studentId)
        }
      },
    )
  }
  if (fetching) {
    Column {
      CircularProgressIndicator()
      Text("Fetching Face Embedding...")
    }
  } else if (embData != null) {
    StudentAttendanceFlow(
      studentId = studentId,
      sessionManager = sessionManager,
      storedEmbData = embData,
      threeFaSensorsScreen = { onReady ->
        ThreeFaSensorsScreen(isLecturer = false, onReady = onReady)
      },
      onAttendanceMarked = {
        // Show success message
      },
    )
  } else {
    Text("Fetching Face Embedding failed")
  }
}
