package io.github.iudah.face_rec_attendance

import android.graphics.RectF
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.PreviewView
import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.ImageProxyTransformFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

class AttFaceAnalyzer(
  private val onFacesDetected: (List<RectF>) -> Unit,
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

    // transform?.let { nonNullTransform ->
    // val coordTransform = CoordinateTransform(imageTransform, nonNullTransform)
    val coordTransform = CoordinateTransform(imageTransform, transform)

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
        imageProxy.close()
      }
      .addOnFailureListener { e ->
        e.printStackTrace()
        imageProxy.close()
      }
    // }
  }
}
