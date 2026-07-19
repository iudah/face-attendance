package io.github.iudah.face_rec_attendance.camera

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

@Composable
fun CroppedFaceCarousel(crops: List<Bitmap>, modifier: Modifier = Modifier) {
  LazyRow(
    modifier = modifier.fillMaxWidth().height(100.dp).background(Color.Black.copy(alpha = 0.8f)),
    contentPadding = PaddingValues(8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items(items = crops, key = { it.hashCode() }) { crop ->
      if (!crop.isRecycled) {
        Image(
          bitmap = crop.asImageBitmap(),
          contentDescription = "Face crops",
          modifier = Modifier.size(84.dp).clip(RoundedCornerShape(8.dp)),
          contentScale = ContentScale.Crop,
        )
      }
    }
  }
}
