package io.github.iudah.face_rec_attendance.camera

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.RectF
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.iudah.face_rec_attendance.BuildConfig

@Composable
fun CameraPreview() {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var detectedFacesRects by remember { mutableStateOf<List<RectF>>(emptyList()) }
  val faceCrops = remember { mutableStateListOf<Bitmap>() }

  // Request cam permission
  val permissionLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
      isGranted ->
      hasPermission = isGranted
    }

  LaunchedEffect(Unit) {
    if (!hasPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    if (hasPermission) {
      CameraPreviewView(
        lifecycleOwner = lifecycleOwner,
        onFacesDetected = { faces -> detectedFacesRects = faces },
        onFacesCropped = { crops ->
          if (BuildConfig.DEBUG) {
            while (faceCrops.size > 8) {
              val oldest = faceCrops.removeFirst()
              if (!oldest.isRecycled) {
                oldest.recycle()
              }
            }

            faceCrops.addAll(crops)
          }
        },
      )
      FaceOverlay(detectedFacesRects)

      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Surface { Text("Faces Detected: ${detectedFacesRects.size}") }
      }

      CroppedFaceCarousel(faceCrops)
    } else {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Column(
          modifier = Modifier.padding(bottom = 32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text("Camera permission required.", modifier = Modifier.padding(bottom = 16.dp))
          Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
            Text("Tap to retry")
          }
        }
      }
    }
  }
}
