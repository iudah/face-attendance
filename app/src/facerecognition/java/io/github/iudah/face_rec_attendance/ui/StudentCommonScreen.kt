package io.github.iudah.face_rec_attendance.ui

import androidx.compose.runtime.Composable
import io.github.iudah.face_rec_attendance.session.SessionManager

@Composable
fun StudentCommonScreen(studentId: String, sessionManager: SessionManager) {
  StudentAttendanceFlow(
    studentId = studentId,
    sessionManager = sessionManager,
    storedEmbData = null,
    onAttendanceMarked = {
      // Show success message
    },
  )
}
