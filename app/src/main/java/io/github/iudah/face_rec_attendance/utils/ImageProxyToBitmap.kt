package io.github.iudah.face_rec_attendance.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream

fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
  val width = imageProxy.width
  val height = imageProxy.height

  val planes = imageProxy.planes
  val yplane = planes[0]
  val uplane = planes[1]
  val vplane = planes[2]

  val ybuffer = yplane.buffer
  val ubuffer = uplane.buffer
  val vbuffer = vplane.buffer

  val ysize = (width * height)
  val uvsize = ysize / 2

  val nv21 = ByteArray(ysize + uvsize)

  var nv21index = 0
  if (width == yplane.rowStride) {
    ybuffer[nv21, 0, ysize]
    nv21index += ysize
  } else {
    for (row in 0 until height) {
      ybuffer.position(row * yplane.rowStride)
      ybuffer.get(nv21, nv21index, width)
      nv21index += width
    }
  }

  val vrowstride = vplane.rowStride
  val vpxlstride = vplane.pixelStride
  val urowstride = uplane.rowStride
  val upxlstride = uplane.pixelStride

  for (y in 0 until height / 2) {
    for (x in 0 until width / 2) {
      val uindex = (x * upxlstride) + (y * urowstride)
      val vindex = (x * vpxlstride) + (y * vrowstride)

      nv21[nv21index++] = vbuffer.get(vindex)
      nv21[nv21index++] = ubuffer.get(uindex)
    }
  }

  val yulImage = YuvImage(nv21, ImageFormat.NV21, imageProxy.width, imageProxy.height, null)

  val out = ByteArrayOutputStream()
  yulImage.compressToJpeg(Rect(0, 0, yulImage.width, yulImage.height), 100, out)
  val imageBytes = out.toByteArray()
  val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

  val rotation = imageProxy.imageInfo.rotationDegrees

  return if (rotation == 0) {
    bitmap
  } else {
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
      bitmap.recycle()
    }
  }
}
