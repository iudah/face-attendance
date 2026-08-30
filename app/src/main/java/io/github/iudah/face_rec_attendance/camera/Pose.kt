package io.github.iudah.face_rec_attendance.camera

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlin.math.abs

sealed class Pose(val label: String) {
  object Neutral : Pose("Neutral")

  object LookingLeft : Pose("Looking Left")

  object LookingRight : Pose("Looking Right")

  object LookingUp : Pose("Looking Up")

  object LookingDown : Pose("Looking Down")

  // object Tilted : Pose("Tilted")
}

fun detectPose(eulerX: Float, eulerY: Float, eulerZ: Float): Pose? {
  val neutralThreshold = 12f
  val angleThresholdMin = 15f
  val angleThresholdMax = 35f

  val absX = abs(eulerX)
  val absY = abs(eulerY)
  val absZ = abs(eulerZ)

  // Neutral: all angles small
  if (absX < neutralThreshold && absY < neutralThreshold && absZ < neutralThreshold) {
    return Pose.Neutral
  }

  // Only classify if we're within the reliable range
  if (absX > angleThresholdMax || absY > angleThresholdMax || absZ > angleThresholdMax) {
    return null // too extreme – skip or ignore
  }

  return when {
    // Left: yaw negative
    eulerY < -angleThresholdMin && absX < neutralThreshold && absZ < neutralThreshold ->
      Pose.LookingLeft
    // Right: yaw positive
    eulerY > angleThresholdMin && absX < neutralThreshold && absZ < neutralThreshold ->
      Pose.LookingRight
    // Up: pitch positive
    eulerX > angleThresholdMin && absY < neutralThreshold && absZ < neutralThreshold ->
      Pose.LookingUp
    // Down: pitch negative
    eulerX < -angleThresholdMin && absY < neutralThreshold && absZ < neutralThreshold ->
      Pose.LookingDown
    // Tilted: roll significant
    // absZ > angleThresholdMin && absX < neutralThreshold && absY < neutralThreshold -> Pose.Tilted
    // Combined angles (e.g., diagonal) – you can ignore or classify as combined
    else -> null
  }
}
