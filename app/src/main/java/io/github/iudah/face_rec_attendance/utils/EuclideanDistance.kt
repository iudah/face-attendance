package io.github.iudah.face_rec_attendance.utils

import kotlin.math.sqrt

fun euclideanDistance(a: FloatArray, b: FloatArray): Float {
  require(a.size == b.size) { "Embeddings are not having same size." }

  var sumOfSqr = 0f

  for (i in a.indices) {
    val diff = a[i] - b[i]
    sumOfSqr += diff * diff
  }

  return sqrt(sumOfSqr)
}
