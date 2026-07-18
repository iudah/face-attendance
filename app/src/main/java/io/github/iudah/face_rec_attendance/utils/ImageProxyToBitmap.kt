package io.github.iudah.face_rec_attendance.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream
import kotlin.ranges.coerceAtMost

fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
  val planes = imageProxy.planes
  val ybuffer = planes[0].buffer
  val ubuffer = planes[1].buffer
  val vbuffer = planes[2].buffer

  val ysize = ybuffer.remaining()
  val usize = ubuffer.remaining()
  val vsize = vbuffer.remaining()

  val nv21 = ByteArray(ysize + usize + vsize)

  ybuffer[nv21, 0, ysize]

  val uvsize = usize.coerceAtMost(vsize)
  for (i in 0 until uvsize) {
    nv21[ysize + i * 2] = ubuffer.get(i)
    nv21[ysize + i * 2 + 1] = vbuffer.get(i)
  }

  val yulImage = YuvImage(nv21, ImageFormat.NV21, imageProxy.width, imageProxy.height, null)

  val out = ByteArrayOutputStream()
  yulImage.compressToJpeg(Rect(0, 0, yulImage.width, yulImage.height), 100, out)
  val imageBytes = out.toByteArray()
  return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
}
