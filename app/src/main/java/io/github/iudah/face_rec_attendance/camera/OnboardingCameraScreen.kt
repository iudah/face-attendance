package io.github.iudah.face_rec_attendance.camera

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.iudah.face_rec_attendance.firebase.FaceEmbeddingData

@Composable
fun OnboardingCameraScreen(studentId: String, onAllPosesCaptured: (FaceEmbeddingData) -> Unit) {

  val context = LocalContext.current

  var capturedPoses = remember { mutableStateMapOf<Pose, FloatArray>() }
  var allPosesCaptured by remember { mutableStateOf(false) }
  var faceCount by remember { mutableStateOf(0) }

  CameraPreview(
    useBackCamera = false,
    isActiveCamera = !allPosesCaptured,
    onFacesDetected = { faces ->
      ContextCompat.getMainExecutor(context).execute {
        val face = faces.firstOrNull() ?: return@execute
        val pose = detectPose(face.eulerX, face.eulerY, face.eulerZ)

        if (pose != null && capturedPoses[pose] == null) {
          capturedPoses[pose] = face.embedding ?: return@execute
          faceCount = capturedPoses.size
          if (capturedPoses.size >= 6) {
            allPosesCaptured = true
          }
        }
      }
    },
    onFacesCropped = {},
  )

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Surface(
      modifier = Modifier.padding(16.dp),
      color = MaterialTheme.colorScheme.primaryContainer,
    ) {
      Text(text = "Poses captured: $faceCount / 6", modifier = Modifier.padding(8.dp))
    }
  }

  if (allPosesCaptured) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
      Button(
        onClick = {
          onAllPosesCaptured(
            FaceEmbeddingData(
              studentId = studentId,
              emb_neutral = capturedPoses[Pose.Neutral],
              emb_left = capturedPoses[Pose.LookingLeft],
              emb_right = capturedPoses[Pose.LookingRight],
              emb_up = capturedPoses[Pose.LookingUp],
              emb_down = capturedPoses[Pose.LookingDown],
              emb_tilted = capturedPoses[Pose.Tilted],
            )
          )
        },
        modifier = Modifier.padding(16.dp),
      ) {
        Text("Continue")
      }
    }
  }
}
