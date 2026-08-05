package io.github.iudah.face_rec_attendance.camera

import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import io.github.iudah.face_rec_attendance.embedding.FaceEmbeddingExtractor
import java.util.concurrent.Executors

@Composable
fun CameraPreviewView(
  lifecycleOwner: LifecycleOwner,
  extractor: FaceEmbeddingExtractor,
  useBackCamera: Boolean = true,
  onFacesDetected: (List<TrackedFace>) -> Unit,
  onFacesCropped: (List<TrackedFace>) -> Unit,
  setEmbeddingEvictor: ((Int) -> Unit) -> Unit,
) {
  AndroidView(
    factory = { ctx ->
      PreviewView(ctx).apply {
        // Set up cam
        scaleType = PreviewView.ScaleType.FIT_CENTER
        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
        cameraProviderFuture.addListener(
          {
            val imageSize = Size(720, 1280)
            val cameraProvider = cameraProviderFuture.get()
            val preview =
              Preview.Builder().setDefaultResolution(imageSize).build().also {
                it.setSurfaceProvider(surfaceProvider)
              }
            val cameraSelector =
              if (useBackCamera) CameraSelector.DEFAULT_BACK_CAMERA
              else CameraSelector.DEFAULT_FRONT_CAMERA
            val resolutionSelector =
              ResolutionSelector.Builder()
                .setResolutionStrategy(
                  ResolutionStrategy(
                    imageSize,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                  )
                )
                .build()
            val analyzer = AttFaceAnalyzer(onFacesDetected, onFacesCropped, extractor)
            setEmbeddingEvictor { trackingId -> analyzer.evictEmbedding(trackingId) }
            addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
              ContextCompat.getMainExecutor(ctx).execute {
                Log.d("AttFaceAnalyzer", "Layout changed")
                getOutputTransform()?.let { transform ->
                  analyzer.updatePreviewTransform(transform)
                  Log.d("AttFaceAnalyzer", "Layout updated")
                }
              }
            }
            val imageAnalysis =
              ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setResolutionSelector(resolutionSelector)
                .build()
                .also { analysis ->
                  analysis.setAnalyzer(Executors.newSingleThreadExecutor(), analyzer)
                }

            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalysis)
          },
          ContextCompat.getMainExecutor(ctx),
        )
      }
    },
    modifier = Modifier.fillMaxSize(),
  )
}
