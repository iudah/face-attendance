package io.github.iudah.face_rec_attendance.firebase

import java.util.Date

data class AttendanceSession(
  val lecturerId: String,
  val sessionUuid: String,
  val courseCode: String,
  val timestamp: Date = Date(),
  val sessionId: Int,
) {
  fun toMap(): Map<String, Any?> =
    mapOf(
      "lecturerId" to lecturerId,
      "sessionUuid" to sessionUuid,
      "courseCode" to courseCode,
      "timestamp" to timestamp,
      "sessionId" to sessionId,
    )

  companion object {
    fun fromMap(map: Map<String, Any?>): AttendanceSession =
      AttendanceSession(
        lecturerId = map["lecturerId"] as? String ?: "",
        sessionUuid = map["sessionUuid"] as? String ?: "",
        courseCode = map["courseCode"] as? String ?: "",
        timestamp = map["timestamp"] as? Date ?: Date(),
        sessionId = (map["sessionId"] as? Number)?.toInt() ?: 0,
      )
  }
}
