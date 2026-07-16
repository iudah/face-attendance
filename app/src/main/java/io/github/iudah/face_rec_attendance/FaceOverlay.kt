package io.github.iudah.face_rec_attendance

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
import com.google.mlkit.vision.face.Face

@Composable
fun FaceOverlay(detectedFaces: List<Face>) {
  Canvas(modifier = Modifier.fillMaxSize()) {
    detectedFaces.forEach { face ->
      val boundBox = face.boundingBox
      val left = boundBox.left.toFloat()
      val top = boundBox.top.toFloat()
      val width = boundBox.width().toFloat()
      val height = boundBox.height().toFloat()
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
