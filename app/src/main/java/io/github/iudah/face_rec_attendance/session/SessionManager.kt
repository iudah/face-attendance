package io.github.iudah.face_rec_attendance.session

interface SessionManager {
  fun createSession(
    lecturerId: String,
    courseCode: String,
    description: String,
    onSuccess: (sessionId: String) -> Unit,
    onFailure: (Exception) -> Unit,
  )

  fun endSession(sessionUuid: String, onSuccess: () -> Unit, onFailure: (Exception) -> Unit)

  fun markAttendance(
    studentId: String,
    sessionUuid: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  )
}
