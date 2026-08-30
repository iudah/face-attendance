package io.github.iudah.face_rec_attendance.camera

import android.content.Context
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import io.github.iudah.face_rec_attendance.embedding.FaceEmbeddingExtractor
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

object CameraManager {
  private var cameraProvider: ProcessCameraProvider? = null
  private var isBound = false
  private val executor = Executors.newFixedThreadPool(3)

  private suspend fun getCameraProvider(context: Context): ProcessCameraProvider {
    return suspendCancellableCoroutine { continuation ->
      val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
      cameraProviderFuture.addListener(
        {
          try {
            continuation.resume(cameraProviderFuture.get())
          } catch (e: Exception) {
            continuation.resumeWithException(e)
          }
        },
        executor, /*ContextCompat.getMainExecutor(context)*/
      )
    }
  }

  suspend fun initialize(context: Context) {
    if (cameraProvider == null) {
      cameraProvider = getCameraProvider(context)
    }
  }

  suspend fun bindCamera(
    context: Context,
    previewView: PreviewView,
    lifecycleOwner: LifecycleOwner,
    extractor: FaceEmbeddingExtractor,
    useBackCamera: Boolean = true,
    onFacesDetected: (List<TrackedFace>) -> Unit,
    onFacesCropped: (List<TrackedFace>) -> Unit,
    setEmbeddingEvictor: ((Int) -> Unit) -> Unit,
    requireLandmark: Boolean = false,
    skipEmbExtract: Boolean = true,
  ) {
    unbindCamera()

    val analyzer =
      AttFaceAnalyzer(onFacesDetected, onFacesCropped, extractor, requireLandmark, skipEmbExtract)

    setEmbeddingEvictor { trackingId -> analyzer.evictEmbedding(trackingId) }

    previewView.post {
      previewView.getOutputTransform()?.let { analyzer.updatePreviewTransform(it) }
    }

    previewView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
      ContextCompat.getMainExecutor(context).execute {
        Log.d("AttFaceAnalyzer", "Layout changed")
        previewView.getOutputTransform()?.let { transform ->
          analyzer.updatePreviewTransform(transform)
          Log.d("AttFaceAnalyzer", "Layout updated")
        }
      }
    }

    val imageSize = Size(480, 640)
    val resolutionSelector =
      ResolutionSelector.Builder()
        .setResolutionStrategy(
          ResolutionStrategy(imageSize, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
        )
        .build()
    val imageAnalysis =
      ImageAnalysis.Builder()
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .setResolutionSelector(resolutionSelector)
        .build()
        .also { analysis -> analysis.setAnalyzer(executor, analyzer) }
    val preview =
      Preview.Builder().setDefaultResolution(imageSize).build().also {
        it.setSurfaceProvider(previewView.surfaceProvider)
      }
    val cameraSelector =
      if (useBackCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA

    cameraProvider?.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalysis)
      ?: return

    isBound = true
  }

  fun unbindCamera() {
    if (!isBound) return
    cameraProvider?.unbindAll()
    isBound = false
  }
}
