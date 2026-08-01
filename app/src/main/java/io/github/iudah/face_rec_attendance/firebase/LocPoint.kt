package io.github.iudah.face_rec_attendance.firebase

data class LocPoint(val longitude: Double, val latitude: Double) {
  fun toMap(): Map<String, Any?> = mapOf("longitude" to longitude, "latitude" to latitude)

  companion object {
    fun fromMap(map: Map<String, Any?>): LocPoint =
      LocPoint(
        longitude = (map["longitude"] as? Number)?.toDouble() ?: 0.0,
        latitude = (map["latitude"] as? Number)?.toDouble() ?: 0.0,
      )
  }
}
