package io.github.iudah.face_rec_attendance.camera

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.iudah.face_rec_attendance.firebase.FaceEmbeddingData
import io.github.iudah.face_rec_attendance.utils.embeddingCosineSimilarity
import kotlinx.coroutines.delay

@Composable
fun VerifyFaceScreen(storedEmbData: FaceEmbeddingData, onFaceVerified: () -> Unit) {

  val context = LocalContext.current

  var isVerifying by remember { mutableStateOf(true) }
  var isMatched by remember { mutableStateOf(false) }
  var hasTimedOut by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf("Looking for face...") }
  var retryTrigger by remember { mutableStateOf(0) }

  LaunchedEffect(retryTrigger) {
    isVerifying = true
    isMatched = false
    hasTimedOut = false
    statusMessage = "Looking for face..."
  }

  CameraPreview(
    useBackCamera = false,
    isActiveCamera = isVerifying && !isMatched,
    onFacesDetected = { faces -> },
    onFacesCropped = { crops ->
      ContextCompat.getMainExecutor(context).execute {
        if (isMatched || !isVerifying) return@execute
        val crop = crops.firstOrNull() ?: return@execute
        val newEmb = crop.embedding ?: return@execute
        // val newEmb = FaceEmbeddingExtractor.extractEmbedding(crop.face)

        val match =
          listOf(
              storedEmbData.emb_neutral,
              storedEmbData.emb_left,
              storedEmbData.emb_right,
              storedEmbData.emb_up,
              storedEmbData.emb_down,
              // storedEmbData.emb_tilted,
            )
            .any { storedEmb ->
              storedEmb != null && embeddingCosineSimilarity(storedEmb, newEmb) > 0.6f
            }
        if (match) {
          isMatched = true
          isVerifying = false
          statusMessage = "Face verified!"
          onFaceVerified()
        } else {
          statusMessage = "Face doesn't match. Keep still..."
        }
      }
    },
    skipEmbExtract = false,
  )

  LaunchedEffect(retryTrigger) {
    delay(15000L)
    if (!isMatched && isVerifying) {
      hasTimedOut = true
      isVerifying = false
      statusMessage = "Timeout: no match found."
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Box(modifier = Modifier.align(Alignment.TopCenter).padding(16.dp)) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(text = statusMessage, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
      }
    }

    if (hasTimedOut && !isMatched) {
      Box(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
        Button(onClick = { retryTrigger++ }) { Text("Retry") }
      }
    }

    if (isMatched) {
      Box(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
        Button(onClick = onFaceVerified) { Text("Continue") }
      }
    }
  }
}
