package io.github.iudah.face_rec_attendance.utils

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

fun haversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
  val earthRadius = 6371000.0

  val toRadians: (Double) -> Double = { deg -> deg * PI / 180.0 }

  val dLat = toRadians(lat2 - lat1)
  val dLon = toRadians(lon2 - lon1)

  val lat1Rad = toRadians(lat1)
  val lat2Rad = toRadians(lat2)

  val a =
    sin(dLat / 2) * sin(dLat / 2) + cos(lat1Rad) * cos(lat2Rad) * sin(dLon / 2) * sin(dLon / 2)
  val c = 2 * atan2(sqrt(a), sqrt(1 - a))

  return earthRadius * c
}
