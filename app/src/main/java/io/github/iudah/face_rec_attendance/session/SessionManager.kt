package io.github.iudah.face_rec_attendance.session

interface SessionManager {
  fun createSession(
    lecturerId: String,
    courseCode: String,
    description: String,
    onSuccess: (sessionId: String) -> Unit,
    onFailure: (Exception) -> Unit,
  )

  fun endSession(sessionId: String, onSuccess: () -> Unit, onFailure: (Exception) -> Unit)

  fun markAttendance(
    studentId: String,
    sessionId: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  )
}
