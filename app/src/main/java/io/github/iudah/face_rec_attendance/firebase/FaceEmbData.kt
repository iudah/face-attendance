package io.github.iudah.face_rec_attendance.firebase

data class FaceEmbeddingData(
  val studentId: String,
  val emb_neutral: FloatArray? = null,
  val emb_left: FloatArray? = null,
  val emb_right: FloatArray? = null,
  val emb_up: FloatArray? = null,
  val emb_down: FloatArray? = null,
  // val emb_tilted: FloatArray? = null,
) {
  fun toMap(): Map<String, Any?> =
    mapOf(
      "studentId" to studentId,
      "emb_neutral" to emb_neutral?.toList(),
      "emb_left" to emb_left?.toList(),
      "emb_right" to emb_right?.toList(),
      "emb_up" to emb_up?.toList(),
      "emb_down" to emb_down?.toList(),
      // "emb_tilted" to emb_tilted?.toList(),
    )

  companion object {
    fun fromMap(map: Map<String, Any?>): FaceEmbeddingData =
      FaceEmbeddingData(
        studentId = map["studentId"] as? String ?: "",
        emb_neutral = (map["emb_neutral"] as? List<Float>)?.toFloatArray() ?: null,
        emb_left = (map["emb_left"] as? List<Float>)?.toFloatArray() ?: null,
        emb_right = (map["emb_right"] as? List<Float>)?.toFloatArray() ?: null,
        emb_up = (map["emb_up"] as? List<Float>)?.toFloatArray() ?: null,
        emb_down = (map["emb_down"] as? List<Float>)?.toFloatArray() ?: null,
        // emb_tilted = (map["emb_tilted"] as? List<Float>)?.toFloatArray() ?: null,
      )
  }
}
