package io.github.iudah.face_rec_attendance.firebase

import java.util.Date

data class AttendanceData(
  val studentId: String = "",
  val timestamp: Date? = null,
  val location: LocPoint? = null,
  val bleRssi: Int = 0,
  val sessionId: Int = 0,
) {
  fun toMap(): Map<String, Any?> =
    mapOf(
      "studentId" to studentId,
      "timestamp" to timestamp,
      "location" to location,
      "bleRssi" to bleRssi,
      "sessionId" to sessionId,
    )

  companion object {
    fun fromMap(map: Map<String, Any?>): AttendanceData =
      AttendanceData(
        studentId = map["studentId"] as? String ?: "",
        timestamp = map["timestamp"] as? Date,
        location = map["location"] as? LocPoint,
        bleRssi = (map["bleRssi"] as? Number)?.toInt() ?: -100,
        sessionId = (map["sessionId"] as? Number)?.toInt() ?: 0,
      )
  }
}
