package io.github.iudah.face_rec_attendance

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat

@Composable
fun CameraPreview() {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  // Request cam permission
  val permissionLauncher =
      rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
          isGranted ->
      }

  LaunchedEffect(Unit) {
    if (
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
    ) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  AndroidView(
      factory = { ctx ->
        PreviewView(ctx).apply {
          // Set up cam
          val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
          cameraProviderFuture.addListener(
              {
                val cameraProvider = cameraProviderFuture.get()
                val preview =
                    Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview)
              },
              ContextCompat.getMainExecutor(ctx),
          )
        }
      },
      modifier = Modifier.fillMaxSize(),
  )
}
