package io.github.iudah.face_rec_attendance.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.ImageProxyTransformFactory
import androidx.camera.view.transform.OutputTransform
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import io.github.iudah.face_rec_attendance.BuildConfig
import io.github.iudah.face_rec_attendance.embedding.FaceEmbeddingExtractor
import io.github.iudah.face_rec_attendance.utils.imageProxyToBitmap
import java.time.Instant

class AttFaceAnalyzer(
  private val onFacesDetected: (List<TrackedFace>) -> Unit,
  private val onFacesCropped: (List<TrackedFace>) -> Unit,
  private val extractor: FaceEmbeddingExtractor,
) : ImageAnalysis.Analyzer {
  private val options =
    FaceDetectorOptions.Builder()
      .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
      .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
      .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
      .enableTracking()
      .build()
  private val detector = FaceDetection.getClient(options)
  private val embeddingCache = mutableMapOf<Int, FloatArray>()

  private var previewViewTransform: OutputTransform? = null

  fun updatePreviewTransform(transform: OutputTransform) {
    previewViewTransform = transform
  }

  fun evictEmbedding(trackingId: Int) {
    embeddingCache.remove(trackingId)
  }

  fun enhanceContrast(bitmap: Bitmap, contrast: Float = 1.2f, brightness: Int = 10): Bitmap {
    val output =
      Bitmap.createBitmap(bitmap.width, bitmap.height, bitmap.config ?: Bitmap.Config.ARGB_8888)
    val cappedBrightness = brightness.coerceIn(-255, 255).toFloat()
    val canvas = Canvas(output)
    val paint = Paint()
    val colormatrix = ColorMatrix()
    colormatrix.set(
      floatArrayOf(
        contrast,
        0f,
        0f,
        0f,
        cappedBrightness,
        0f,
        contrast,
        0f,
        0f,
        cappedBrightness,
        0f,
        0f,
        contrast,
        0f,
        cappedBrightness,
        0f,
        0f,
        0f,
        1f,
        0f,
      )
    )
    paint.colorFilter = ColorMatrixColorFilter(colormatrix)
    canvas.drawBitmap(bitmap, 0f, 0f, paint)
    return output
  }

  override fun analyze(imageProxy: ImageProxy) {
    val transform = previewViewTransform ?: return

    val mediaImage =
      imageProxy.image
        ?: run {
          imageProxy.close()
          return
        }
    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

    val imageTransform =
      ImageProxyTransformFactory()
        .apply { isUsingRotationDegrees = true }
        .getOutputTransform(imageProxy)

    val coordTransform = CoordinateTransform(imageTransform, transform)
    val unenhancedBitmap = imageProxyToBitmap(imageProxy)
    val bitmap = enhanceContrast(unenhancedBitmap).also { unenhancedBitmap.recycle() }

    detector
      .process(inputImage)
      .addOnSuccessListener { faces ->
        val targetWidth = 112
        val targetHeight = 112
        val facesRects_ =
          faces.map { face ->
            val boundBox = face.boundingBox
            val rect = RectF(boundBox)

            val padding = 10f

            val left = (rect.left - padding).toInt().coerceIn(0, bitmap.width - 1)
            val top = (rect.top - padding).toInt().coerceIn(0, bitmap.height - 1)
            val right = (rect.right - padding).toInt().coerceIn(left + 1, bitmap.width)
            val bottom = (rect.bottom - padding).toInt().coerceIn(top + 1, bitmap.height)
            val width = right - left
            val height = bottom - top

            val crop = Bitmap.createBitmap(bitmap, left, top, width, height)

            val leftEyeOpenProb = face.getLeftEyeOpenProbability() ?: 0f
            val rightEyeOpenProb = face.getRightEyeOpenProbability() ?: 0f
            val trackingId: Int = face.trackingId ?: -1

            val eulerX = face.getHeadEulerAngleX() ?: 0f
            val eulerY = face.getHeadEulerAngleY() ?: 0f
            val eulerZ = face.getHeadEulerAngleZ() ?: 0f

            coordTransform.mapRect(rect)

            val faceBmp =
              Bitmap.createScaledBitmap(crop, targetWidth, targetHeight, true).also {
                crop.recycle()
              }
            val faceEmbedding =
              embeddingCache[trackingId]
                ?: run {
                  val emb = extractor.extractEmbedding(faceBmp)
                  if (emb != null) embeddingCache[trackingId] = emb
                  emb
                }

            if (BuildConfig.DEBUG) {
              Log.d(
                "AttFaceEmbedding",
                "Vector size: ${faceEmbedding?.size}, first three ${faceEmbedding?.take(3)}",
              )
            }

            TrackedFace(
              faceRect = rect,
              eyesOpen = leftEyeOpenProb > 0.5f && rightEyeOpenProb > 0.5f,
              trackingId = trackingId,
              lastSeen = Instant.now(),
              face = faceBmp,
              embedding = faceEmbedding,
              eulerX = eulerX,
              eulerY = eulerY,
              eulerZ = eulerZ,
            )
          }
        onFacesDetected(facesRects_)
        onFacesCropped(facesRects_)
        imageProxy.close()
      }
      .addOnFailureListener { e ->
        e.printStackTrace()
        imageProxy.close()
      }
  }
}
