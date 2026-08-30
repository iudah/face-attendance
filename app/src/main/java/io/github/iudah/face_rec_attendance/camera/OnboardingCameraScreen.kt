package io.github.iudah.face_rec_attendance.camera

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import io.github.iudah.face_rec_attendance.embedding.FaceEmbeddingExtractor
import io.github.iudah.face_rec_attendance.firebase.FaceEmbeddingData
import java.util.concurrent.Executors

@Composable
fun OnboardingCameraScreen(
  studentId: String,
  onAllPosesCaptured: (FaceEmbeddingData, () -> Unit) -> Unit,
) {

  val context = LocalContext.current
  val executor = Executors.newSingleThreadExecutor()

  var capturedPoses = remember { mutableStateMapOf<Pose, FloatArray>() }
  var allPosesCaptured by remember { mutableStateOf(false) }
  var pushingEmb by remember { mutableStateOf(false) }
  var faceCount by remember { mutableStateOf(0) }

  val poseInstructions =
    mapOf(
      Pose.Neutral to "Look straight at the camera",
      Pose.LookingLeft to "Turn your head slightly left",
      Pose.LookingRight to "Turn your head slightly right",
      Pose.LookingUp to "Look slightly up",
      Pose.LookingDown to "Look slightly down",
      // Pose.Tilted to "Tilt your head to one side",
    )

  val allPoses =
    listOf(
      Pose.Neutral,
      Pose.LookingLeft,
      Pose.LookingRight,
      Pose.LookingUp,
      Pose.LookingDown,
      // Pose.Tilted,
    )

  val missingPoses = allPoses.filter { !capturedPoses.containsKey(it) }
  val nextPose = missingPoses.firstOrNull()
  val instructionText = nextPose?.let { poseInstructions[it] } ?: "All poses captured!"

  CameraPreview(
    useBackCamera = false,
    isActiveCamera = !allPosesCaptured,
    onFacesDetected = { faces ->
      executor.execute {
        val face = faces.firstOrNull() ?: return@execute
        val pose = detectPose(face.eulerX, face.eulerY, face.eulerZ)
        if (pose != null && capturedPoses[pose] == null) {
          val emb = face.face?.let { FaceEmbeddingExtractor.extractEmbedding(it) }
          if (emb != null) {
            // Update UI on main thread
            ContextCompat.getMainExecutor(context).execute {
              capturedPoses[pose] = emb
              faceCount = capturedPoses.size
              if (faceCount >= 5) allPosesCaptured = true
            }
          }
        }
      }
    },
    /*
        onFacesDetected = { faces ->
          ContextCompat.getMainExecutor(context).execute {
            val face = faces.firstOrNull() ?: return@execute
            val pose = detectPose(face.eulerX, face.eulerY, face.eulerZ)

            if (pose != null && capturedPoses[pose] == null) {
              // Compute embedding here
              // capturedPoses[pose] = face.embedding ?: return@execute
              val faceBmp =face.face?:return@execute
              capturedPoses[pose] = FaceEmbeddingExtractor.extractEmbedding(faceBmp)?:return@execute
              faceCount = capturedPoses.size
              if (capturedPoses.size >= 5) {
                allPosesCaptured = true
              }
            }
          }
        },
    */
    onFacesCropped = {},
    requireLandmark = true,
  )

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Surface(
      modifier = Modifier.padding(16.dp),
      color = MaterialTheme.colorScheme.primaryContainer,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "Poses captured: $faceCount / 5", modifier = Modifier.padding(8.dp))
        Text(instructionText, style = MaterialTheme.typography.bodyMedium)
      }
    }
  }

  if (allPosesCaptured) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
      Button(
        onClick = {
          pushingEmb = true
          onAllPosesCaptured(
            FaceEmbeddingData(
              studentId = studentId,
              emb_neutral = capturedPoses[Pose.Neutral],
              emb_left = capturedPoses[Pose.LookingLeft],
              emb_right = capturedPoses[Pose.LookingRight],
              emb_up = capturedPoses[Pose.LookingUp],
              emb_down = capturedPoses[Pose.LookingDown],
              // emb_tilted = capturedPoses[Pose.Tilted],
            ),
            { pushingEmb = false },
          )
        },
        modifier = Modifier.padding(16.dp),
        enabled = !pushingEmb,
      ) {
        if (pushingEmb) CircularProgressIndicator(modifier = Modifier.size(16.dp))
        else Text("Continue")
      }
    }
  }
}
