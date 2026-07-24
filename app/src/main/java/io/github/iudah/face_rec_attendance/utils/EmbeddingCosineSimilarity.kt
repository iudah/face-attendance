package io.github.iudah.face_rec_attendance.utils

import kotlin.math.sqrt

fun embeddingCosineSimilarity(a: FloatArray, b: FloatArray): Float {
  require(a.size == b.size) { "Embeddings are not having same size." }

  var dot = 0.0f
  var normA = 0.0f
  var normB = 0.0f

  for (i in a.indices) {
    dot += a[i] * b[i]
    normA += a[i] * a[i]
    normB += b[i] * b[i]
  }

  return if (normA <= 1e-5f || normB <= 1e-5f) 0f
  else {
    dot / (sqrt(normA) * sqrt(normB))
  }
}
