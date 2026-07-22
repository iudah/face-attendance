package io.github.iudah.face_rec_attendance.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun FaceOverlay(detectedFacesRects: List<TrackedFace>) {
  Canvas(modifier = Modifier.fillMaxSize()) {
    detectedFacesRects.forEach { faceData ->
      val rect = faceData.faceRect
      val left = rect.left.coerceIn(0f, size.width)
      val top = rect.top.coerceIn(0f, size.height)
      val right = rect.right.coerceIn(left, size.width)
      val bottom = rect.bottom.coerceIn(top, size.height)
      val width = right - left
      val height = bottom - top
      val stroke = 4.dp.toPx()
      drawRect(
        color = Color.White,
        topLeft = Offset(left, top),
        size = Size(width, height),
        style = Stroke(width = stroke),
      )
    }
  }
}
