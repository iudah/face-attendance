package io.github.iudah.face_rec_attendance.camera

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.PreviewView
import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.ImageProxyTransformFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import io.github.iudah.face_rec_attendance.utils.imageProxyToBitmap

class AttFaceAnalyzer(
  private val onFacesDetected: (List<RectF>) -> Unit,
  private val onFacesCropped: (List<Bitmap>) -> Unit,
  private val previewView: PreviewView,
) : ImageAnalysis.Analyzer {
  private val options =
    FaceDetectorOptions.Builder()
      .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
      .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
      .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
      .build()
  private val detector = FaceDetection.getClient(options)

  override fun analyze(imageProxy: ImageProxy) {
    val transform = previewView.getOutputTransform() ?: return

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
    val bitmap = imageProxyToBitmap(imageProxy)

    detector
      .process(inputImage)
      .addOnSuccessListener { faces ->
        val facesRects =
          faces.map { face ->
            val boundBox = face.boundingBox
            val rect = RectF(boundBox)

            coordTransform.mapRect(rect)
            rect
          }
        onFacesDetected(facesRects)

        val targetWidth = 112
        val targetHeight = 112
        val crops =
          facesRects.map { rect ->
            val left = rect.left.toInt().coerceIn(0, bitmap.width - 1)
            val top = rect.top.toInt().coerceIn(0, bitmap.height - 1)
            val right = rect.right.toInt().coerceIn(left + 1, bitmap.width)
            val bottom = rect.bottom.toInt().coerceIn(top + 1, bitmap.height)
            val width = right - left
            val height = bottom - top

            val crop = Bitmap.createBitmap(bitmap, left, top, width, height)
            Bitmap.createScaledBitmap(crop, targetWidth, targetHeight, true).also { crop.recycle() }
          }
        onFacesCropped(crops)

        imageProxy.close()
      }
      .addOnFailureListener { e ->
        e.printStackTrace()
        imageProxy.close()
      }
  }
}
