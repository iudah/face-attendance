package io.github.iudah.face_rec_attendance.camera

import android.content.Context
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.LifecycleOwner
import io.github.iudah.face_rec_attendance.embedding.FaceEmbeddingExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun CameraPreviewView(
    lifecycleOwner: LifecycleOwner,
    extractor: FaceEmbeddingExtractor,
    useBackCamera: Boolean = true,
    onFacesDetected: (List<TrackedFace>) -> Unit,
    onFacesCropped: (List<TrackedFace>) -> Unit,
    setEmbeddingEvictor: ((Int) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FIT_CENTER
                previewView = this  // store reference
            }
        },
        modifier = Modifier.fillMaxSize()
    )

    // Bind the camera when the view is available and the lifecycle is stable.
    DisposableEffect(previewView, lifecycleOwner, extractor, useBackCamera) {
        val view = previewView
        val job = if (view != null) {
            CoroutineScope(Dispatchers.Main).launch {
                // Ensure the camera provider is initialized.
                CameraManager.initialize(context)
                CameraManager.bindCamera(
                    context,
                    view,
                    lifecycleOwner,
                    extractor,
                    useBackCamera,
                    onFacesDetected,
                    onFacesCropped,
                    setEmbeddingEvictor
                )
            }
        } else {
            null
        }

        onDispose {
            job?.cancel()
            CameraManager.unbindCamera()
        }
    }
}