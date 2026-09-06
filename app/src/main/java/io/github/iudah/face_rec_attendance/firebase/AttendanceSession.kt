package io.github.iudah.face_rec_attendance.firebase

import com.google.firebase.Timestamp

data class AttendanceSession(
  val lecturerId: String,
  val sessionUuid: String,
  val courseCode: String,
  val sessionId: Int,
  val docId: String = "",
  val createdAt: Timestamp = Timestamp.now(),
  val isActive: Boolean,
  val location: LocPoint? = null,
) {
  fun toMap(): Map<String, Any?> =
    mapOf(
      "lecturerId" to lecturerId,
      "sessionUuid" to sessionUuid,
      "courseCode" to courseCode,
      "sessionId" to sessionId,
      "docId" to docId,
      "createdAt" to createdAt,
      "isActive" to isActive,
      "location" to location?.toMap(),
    )

  companion object {
    fun fromMap(map: Map<String, Any?>): AttendanceSession =
      AttendanceSession(
        lecturerId = map["lecturerId"] as? String ?: "",
        sessionUuid = map["sessionUuid"] as? String ?: "",
        courseCode = map["courseCode"] as? String ?: "",
        createdAt = map["createdAt"] as? Timestamp ?: Timestamp.now(),
        sessionId = (map["sessionId"] as? Number)?.toInt() ?: 0,
        docId = map["docId"] as? String ?: "",
        isActive = map["isActive"] as? Boolean ?: false,
        location =
          LocPoint.fromMap(
            map["location"] as? Map<String, Any?>
              ?: mapOf<String, Any?>("longitude" to 0.0, "latitude" to 0.0)
          ),
      )
  }
}
