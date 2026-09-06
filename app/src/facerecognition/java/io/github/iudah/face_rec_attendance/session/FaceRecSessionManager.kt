package io.github.iudah.face_rec_attendance.session

import io.github.iudah.face_rec_attendance.firebase.AttendanceSession
import io.github.iudah.face_rec_attendance.firebase.FirebaseConn

class FaceRecSessionManager : SessionManager {
  override fun createSession(
    lecturerId: String,
    courseCode: String,
    description: String,
    onSuccess: (String) -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    FirebaseConn.saveAttendanceSession(
      AttendanceSession(
        lecturerId = lecturerId,
        sessionUuid = "",
        courseCode = courseCode,
        sessionId = 0,
        isActive = true,
      ),
      onSuccess = onSuccess,
      onFailure = onFailure,
    )
  }

  override fun endSession(
    sessionId: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    FirebaseConn.updateSessionStatus(sessionId, false, onSuccess, onFailure)
  }

  override fun markAttendance(
    studentId: String,
    sessionId: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    FirebaseConn.addToTempAttendance(studentId, sessionId, onSuccess, onFailure)
  }
}
