package io.github.iudah.face_rec_attendance.firebase

import com.google.firebase.Timestamp

data class TempAttendance(
  val studentId: String,
  val docId: String,
  val timestamp: Timestamp = Timestamp.now(),
  val verified: Boolean = true,
) {
  fun toMap(): Map<String, Any?> =
    mapOf(
      "studentId" to studentId,
      "docId" to docId,
      "timestamp" to timestamp,
      "verified" to verified,
    )

  companion object {
    fun fromMap(map: Map<String, Any?>): TempAttendance =
      TempAttendance(
        studentId = map["studentId"] as? String ?: "",
        docId = map["docId"] as? String ?: "",
        timestamp = map["timestamp"] as? Timestamp ?: Timestamp.now(),
        verified = map["verified"] as? Boolean ?: true,
      )
  }
}
