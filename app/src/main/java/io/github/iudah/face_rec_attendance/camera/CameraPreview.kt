package io.github.iudah.face_rec_attendance.camera

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.iudah.face_rec_attendance.BuildConfig
import io.github.iudah.face_rec_attendance.embedding.FaceEmbeddingExtractor
import io.github.iudah.face_rec_attendance.utils.embeddingCosineSimilarity
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

@Composable
fun CameraPreview(
  useBackCamera: Boolean = true,
  isActiveCamera: Boolean = true,
  onFacesDetected: ((List<TrackedFace>) -> Unit)? = null,
  onFacesCropped: ((List<TrackedFace>) -> Unit)? = null,
  requireLandmark: Boolean = false,
  skipEmbExtract: Boolean = true,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  var dummyFaceEmb = remember { FloatArray(FaceEmbeddingExtractor.EMBEDDING_SIZE) }
  var dummyFaceMatched by remember { mutableStateOf(false) }
  var dummyFaceSet by remember { mutableStateOf(false) }

  var evictEmbedding: ((Int) -> Unit)? = null
  var detectedFacesRects by remember { mutableStateOf<List<TrackedFace>>(emptyList()) }
  val faceCropsData = remember { mutableStateMapOf<Int, TrackedFace>() }
  val extractor = FaceEmbeddingExtractor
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

  val facesDetectedCallback =
    onFacesDetected
      ?: { faces ->
        ContextCompat.getMainExecutor(context).execute { detectedFacesRects = faces }
      }
  val facesCroppedCallback =
    onFacesCropped
      ?: { crops ->
        if (BuildConfig.DEBUG) {
          ContextCompat.getMainExecutor(context).execute {
            val now = Instant.now()

            crops.forEach { crop ->
              val oldface = faceCropsData[crop.trackingId]
              if (oldface != null) {
                faceCropsData.remove(crop.trackingId)
                oldface.face?.let {
                  if (!it.isRecycled && crop.face != it) {
                    it.recycle()
                  }
                }
                crop.blinked =
                  if (oldface.blinked) {
                    oldface.blinked
                  } else {
                    oldface.eyesOpen != crop.eyesOpen
                  }
              }

              faceCropsData[crop.trackingId] = crop

              if (BuildConfig.TEST_ONE_FACE) {
                if (!dummyFaceSet) {
                  crop.embedding?.copyInto(dummyFaceEmb)
                  dummyFaceSet = true
                } else {
                  if (crop.embedding != null) {
                    val newEmb = crop.embedding
                    dummyFaceMatched = embeddingCosineSimilarity(dummyFaceEmb, newEmb) > 0.6f
                    Log.d("MatchEmbedding", "Embedding matched: $dummyFaceMatched")
                  }
                }
              }

              faceCropsData.entries.removeAll { entry ->
                if (Duration.between(entry.value.lastSeen, now).seconds > 2) {
                  evictEmbedding?.invoke(entry.value.trackingId)
                  true
                } else false
              }
            }
          }
        }
      }

  if (isActiveCamera) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (hasPermission) {
        CameraPreviewView(
          useBackCamera = useBackCamera,
          lifecycleOwner = lifecycleOwner,
          extractor = extractor,
          setEmbeddingEvictor = { callback ->
            if (evictEmbedding == null) evictEmbedding = callback
          },
          onFacesDetected = facesDetectedCallback,
          onFacesCropped = facesCroppedCallback,
          requireLandmark = requireLandmark,
          skipEmbExtract = skipEmbExtract,
        )
        FaceOverlay(detectedFacesRects)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          Surface { Text("Faces Detected: ${detectedFacesRects.size}") }
        }

        Column(
          modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (BuildConfig.TEST_ONE_FACE) {
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(4.dp))
                  .size(16.dp)
                  .background(if (dummyFaceMatched) Color.Green else Color.Red)
            )
          }

          CroppedFaceCarousel(faceCropsData.entries.map { it.value }.toSet())
        }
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

  // clean-up for when no face is beingng processsed  onr onFacesCropped is unreachable
  LaunchedEffect(Unit) {
    if (BuildConfig.DEBUG) {
      while (true) {
        delay(2000)
        ContextCompat.getMainExecutor(context).execute {
          faceCropsData.entries.removeAll { entry ->
            if (Duration.between(entry.value.lastSeen, Instant.now()).seconds > 2) {
              evictEmbedding?.invoke(entry.value.trackingId)
              true
            } else false
          }
        }
      }
    }
  }
}
