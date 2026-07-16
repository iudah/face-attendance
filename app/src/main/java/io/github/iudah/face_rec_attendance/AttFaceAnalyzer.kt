package io.github.iudah.face_rec_attendance

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

class AttFaceAnalyzer(private val onFacesDetected: (List<Face>) -> Unit) : ImageAnalysis.Analyzer {
  private val options =
    FaceDetectorOptions.Builder()
      .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
      .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
      .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
      .build()
  private val detector = FaceDetection.getClient(options)

  override fun analyze(imageProxy: ImageProxy) {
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
        onFacesDetected(faces)
        imageProxy.close()
      }
      .addOnFailureListener { e ->
        e.printStackTrace()
        imageProxy.close()
      }
  }
}
