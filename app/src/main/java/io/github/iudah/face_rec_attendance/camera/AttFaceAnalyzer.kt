package io.github.iudah.face_rec_attendance.camera

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.ImageProxyTransformFactory
import androidx.camera.view.transform.OutputTransform
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import io.github.iudah.face_rec_attendance.embedding.FaceEmbeddingExtractor
import io.github.iudah.face_rec_attendance.utils.imageProxyToBitmap
import java.time.Instant

class AttFaceAnalyzer(
  private val onFacesDetected: (List<TrackedFace>) -> Unit,
  private val onFacesCropped: (List<TrackedFace>) -> Unit,
  private val extractor: FaceEmbeddingExtractor,
  private val requireLandmark: Boolean = false,
  private val skipEmbExtract: Boolean = true,
) : ImageAnalysis.Analyzer {

  private val options =
    if (!requireLandmark) {
      FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .enableTracking()
        .build()
    } else {
      FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .enableTracking()
        .build()
    }

  private val detector = FaceDetection.getClient(options)
  private val embeddingCache = mutableMapOf<Int, FloatArray>()
  private val timingCache = mutableMapOf<Int, Long>()
  private val faceCache = mutableMapOf<Int, Bitmap>()
  private var previewViewTransform: OutputTransform? = null

  private val imageTransform = ImageProxyTransformFactory().apply { isUsingRotationDegrees = true }

  fun updatePreviewTransform(transform: OutputTransform) {
    previewViewTransform = transform
  }

  fun evictEmbedding(trackingId: Int) {
    embeddingCache.remove(trackingId)
    faceCache.remove(trackingId)?.recycle()
    timingCache.remove(trackingId)
  }

  override fun analyze(imageProxy: ImageProxy) {
    val transform =
      previewViewTransform
        ?: run {
          imageProxy.close()
          return
        }

    val mediaImage =
      imageProxy.image
        ?: run {
          imageProxy.close()
          return
        }

    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

    detector
      .process(inputImage)
      .addOnSuccessListener { faces ->
        if (faces.isEmpty()) {
          onFacesDetected(emptyList())
          onFacesCropped(emptyList())
          imageProxy.close()
          return@addOnSuccessListener
        }

        val unenhancedBitmap = imageProxyToBitmap(imageProxy)
        val coordTransform =
          CoordinateTransform(imageTransform.getOutputTransform(imageProxy), transform)

        val targetWidth = 112
        val targetHeight = 112

        val facesRects =
          faces.map { face ->
            val boundBox = face.boundingBox
            val rect = RectF(boundBox)

            val padding = 10f
            val left = (rect.left - padding).toInt().coerceIn(0, unenhancedBitmap.width - 1)
            val top = (rect.top - padding).toInt().coerceIn(0, unenhancedBitmap.height - 1)
            val right = (rect.right + padding).toInt().coerceIn(left + 1, unenhancedBitmap.width)
            val bottom = (rect.bottom + padding).toInt().coerceIn(top + 1, unenhancedBitmap.height)

            val trackingId = face.trackingId ?: -1
            // evict old embedding on time limit
            var lastExtractionTime = timingCache[trackingId] ?: 0L
            val now = System.currentTimeMillis()
            if (now - lastExtractionTime >= 1500) {
              evictEmbedding(trackingId)
              timingCache[trackingId] = now
            }
            val cachedEmbedding = embeddingCache[trackingId]

            val faceBmp =
              if (!requireLandmark && cachedEmbedding != null) {
                faceCache[trackingId]
              } else {
                val crop =
                  Bitmap.createBitmap(unenhancedBitmap, left, top, right - left, bottom - top)
                val scaled = Bitmap.createScaledBitmap(crop, targetWidth, targetHeight, true)
                crop.recycle()
                faceCache[trackingId]?.recycle()
                faceCache[trackingId] = scaled
                scaled
              }

            val embedding =
              if (skipEmbExtract) null
              else {
                cachedEmbedding
                  ?: run {
                    faceBmp
                      ?.let { extractor.extractEmbedding(it) }
                      ?.also { embeddingCache[trackingId] = it }
                  }
              }

            coordTransform.mapRect(rect)

            TrackedFace(
              faceRect = rect,
              eyesOpen =
                (face.leftEyeOpenProbability ?: 0f) > 0.5f &&
                  (face.rightEyeOpenProbability ?: 0f) > 0.5f,
              trackingId = trackingId,
              lastSeen = Instant.now(),
              face = faceBmp,
              embedding = embedding,
              eulerX = face.headEulerAngleX ?: 0f,
              eulerY = face.headEulerAngleY ?: 0f,
              eulerZ = face.headEulerAngleZ ?: 0f,
            )
          }

        unenhancedBitmap.recycle()
        onFacesDetected(facesRects)
        onFacesCropped(facesRects)
        imageProxy.close()
      }
      .addOnFailureListener { imageProxy.close() }
  }
}
