package io.github.iudah.face_rec_attendance.embedding

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import io.github.iudah.face_rec_attendance.BuildConfig
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import org.tensorflow.lite.Interpreter

object FaceEmbeddingExtractor {
  // private val context: Context)
  private val width = 112
  private val height = 112
  private var inferenceInterpreter: Interpreter? = null
  private const val MODEL_FILENAME = "mobilefacenet.tflite"
  private val buffer =
    ByteBuffer.allocateDirect(4 * width * height * 3).apply { order(ByteOrder.nativeOrder()) }

  const val EMBEDDING_SIZE = 192

  fun initialize(context: Context) {
    if (inferenceInterpreter == null) {
      val modelBuffer = loadModelFile(context)
      val options = Interpreter.Options().apply { setNumThreads(4) }
      inferenceInterpreter = Interpreter(modelBuffer, options)
      warmUp()
    }
  }

  private fun loadModelFile(context: Context): MappedByteBuffer {
    context.assets.openFd(MODEL_FILENAME).use { assetFileDescriptor ->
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
    val outputBuffer = Array(1) { FloatArray(EMBEDDING_SIZE) }
    var then: Long = 0
    if (BuildConfig.DEBUG) {
      then = System.currentTimeMillis()
    }

    val interpreter = inferenceInterpreter ?: return null
    interpreter.run(inputBuffer, outputBuffer)

    if (BuildConfig.DEBUG) {
      Log.d("InferenceTime", "Inference time: ${System.currentTimeMillis()-then}")
    }

    return outputBuffer[0]
  }

  fun bitmapToFloatBuffer(bitmap: Bitmap): ByteBuffer {
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

    buffer.clear()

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

  fun warmUp() {
    val pixels = width * height

    buffer.clear()

    for (pxl in 0 until pixels) {
      buffer.putFloat(1f)
      buffer.putFloat(1f)
      buffer.putFloat(1f)
    }

    computeEmbedding(buffer)
    if (BuildConfig.DEBUG) {
      Log.d("EmbeddingWarmUp", "Warm up done!")
    }
  }

  fun close() {
    inferenceInterpreter?.close()
    inferenceInterpreter = null
  }
}
