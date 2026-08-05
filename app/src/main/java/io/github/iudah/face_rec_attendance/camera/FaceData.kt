package io.github.iudah.face_rec_attendance.camera

import android.graphics.Bitmap
import android.graphics.RectF
import java.time.Instant

data class TrackedFace(
  val trackingId: Int,
  val faceRect: RectF,
  var face: Bitmap? = null,
  val eyesOpen: Boolean,
  var blinked: Boolean = false,
  var lastSeen: Instant,
  val embedding: FloatArray?,
  val eulerX: Float,
  val eulerY: Float,
  val eulerZ: Float,
)
