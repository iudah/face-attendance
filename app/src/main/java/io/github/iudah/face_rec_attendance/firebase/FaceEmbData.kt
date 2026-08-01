package io.github.iudah.face_rec_attendance.firebase

data class FaceEmbeddingData(
  val studentId: String,
  val emb_0: List<Float>?,
  val emb_1: List<Float>?,
  val emb_2: List<Float>?,
  val emb_3: List<Float>?,
  val emb_4: List<Float>?,
  val emb_5: List<Float>?,
) {
  fun toMap(): Map<String, Any?> =
    mapOf(
      "studentId" to studentId,
      "emb_0" to emb_0,
      "emb_1" to emb_1,
      "emb_2" to emb_2,
      "emb_3" to emb_3,
      "emb_4" to emb_4,
      "emb_5" to emb_5,
    )

  companion object {
    fun fromMap(map: Map<String, Any?>): FaceEmbeddingData =
      FaceEmbeddingData(
        studentId = map["studentId"] as? String ?: "",
        emb_0 = map["emb_0"] as? List<Float>?,
        emb_1 = map["emb_1"] as? List<Float>?,
        emb_2 = map["emb_2"] as? List<Float>?,
        emb_3 = map["emb_3"] as? List<Float>?,
        emb_4 = map["emb_4"] as? List<Float>?,
        emb_5 = map["emb_5"] as? List<Float>?,
      )
  }
}
