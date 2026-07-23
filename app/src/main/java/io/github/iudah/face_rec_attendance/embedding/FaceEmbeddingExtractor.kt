package io.github.iudah.face_rec_attendance.embedding

import android.content.Context
import android.graphics.Bitmap
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import org.tensorflow.lite.Interpreter

object FaceEmbeddingExtractor {
  // private val context: Context)
  private var inferenceInterpreter: Interpreter? = null
  private const val modelFilename = "mobilefacenet.tflite"

  fun initialize(context: Context) {
    if (inferenceInterpreter == null) {
      val modelBuffer = loadModelFile(context)
      inferenceInterpreter = Interpreter(modelBuffer)
      warmUp()
    }
  }

  private fun loadModelFile(context: Context): MappedByteBuffer {
    context.assets.openFd(modelFilename).use { assetFileDescriptor ->
      FileInputStream(assetFileDescriptor.fileDescriptor).use { inputStream ->
        val fileChannel = inputStream.channel
        return fileChannel.map(
          FileChannel.MapMode.READ_ONLY,
          assetFileDescriptor.startOffset,
          assetFileDescriptor.declaredLength,
        )
      }
    }
  }

  fun extractEmbedding(sizedBitmap: Bitmap): FloatArray? {
    if (sizedBitmap.isRecycled) return null
    val bitmap =
      if (sizedBitmap.width != 112 || sizedBitmap.height != 112) {
        Bitmap.createScaledBitmap(sizedBitmap, 112, 112, true)
      } else sizedBitmap

    val inputBuffer = bitmapToFloatBuffer(bitmap)

    if (bitmap != sizedBitmap && !bitmap.isRecycled()) {
      bitmap.recycle()
    }

    return computeEmbedding(inputBuffer)
  }

  fun computeEmbedding(inputBuffer: ByteBuffer): FloatArray? {
    val embeddingSize = 192
    val outputBuffer = Array(1) { FloatArray(embeddingSize) }

    val interpreter = inferenceInterpreter ?: return null
    interpreter.run(inputBuffer, outputBuffer)

    return outputBuffer[0]
  }

  fun bitmapToFloatBuffer(bitmap: Bitmap): ByteBuffer {
    val width = 112
    val height = 112
    val buffer = ByteBuffer.allocateDirect(4 * width * height * 3)
    buffer.order(ByteOrder.nativeOrder())

    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

    for (pxl in pixels) {
      val r = ((pxl shr 16) and 0xff) / 255f
      val g = ((pxl shr 8) and 0xff) / 255f
      val b = (pxl and 0xff) / 255f

      // map [0,1] to [-1, 1] for MobileFaceNet
      buffer.putFloat((r - 0.5f) * 2f)
      buffer.putFloat((g - 0.5f) * 2f)
      buffer.putFloat((b - 0.5f) * 2f)
    }

    return buffer
  }

  fun warmUp(): Unit {
    val width = 112
    val height = 112
    val buffer = ByteBuffer.allocateDirect(4 * width * height * 3)
    buffer.order(ByteOrder.nativeOrder())

    val pixels = width * height

    for (pxl in 0 until pixels) {
      buffer.putFloat(1f)
      buffer.putFloat(1f)
      buffer.putFloat(1f)
    }

    computeEmbedding(buffer)
  }

  fun close() {
    inferenceInterpreter?.close()
    inferenceInterpreter = null
  }
}
