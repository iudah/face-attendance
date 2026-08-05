package io.github.iudah.face_rec_attendance

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.google.firebase.auth.FirebaseUser
import io.github.iudah.face_rec_attendance.firebase.FirebaseConn
import io.github.iudah.face_rec_attendance.storedstate.AppPrefs
import io.github.iudah.face_rec_attendance.ui.LoginOnboardingScreen
import io.github.iudah.face_rec_attendance.ui.theme.AppTheme
import io.github.iudah.face_rec_attendance.camera.OnboardingCameraScreen
import io.github.iudah.face_rec_attendance.firebase.FaceEmbeddingData 
import io.github.iudah.face_rec_attendance.camera.VerifyFaceScreen

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AppPrefs.init(this)
    val firebaseInitd = FirebaseConn.initialize(this)
    val ctx = this
    setContent {
      AppTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          var onboarded by remember { mutableStateOf(AppPrefs.isOnboardingCompleted()) }
          var user by remember { mutableStateOf<FirebaseUser?>(null /*FirebaseConn.getUser()*/) }
          var newUser by remember { mutableStateOf(false) }
          var matricNo by remember {mutableStateOf("")}

          val signInToFirebase: (matric: String, password: String) -> Unit = { matric, password ->
          matricNo=matric
            // Sign in to Firestore
            FirebaseConn.signIn(
              matric,
              password,
              { isNewUserObject ->
                isNewUserObject?.let { isNewUser ->
                  user = FirebaseConn.getUser()
                  if (isNewUser) {
                    // Add face
                    newUser = true
                  }
                }
                  ?: run {
                    // Failed to sign in
                    Toast.makeText(ctx, "Sign-in failed.", Toast.LENGTH_SHORT).show()
                    // Do not go to next screen
                  }
              },
            )
          }

          if (firebaseInitd) {
            user = FirebaseConn.getUser()

            Box {
              when {
                user == null ->
                  LoginOnboardingScreen(
                    isOnboarding = onboarded == false,
                    onAction = { matric, password ->
                    matricNo=matric
                      // Sign up
                      if (!onboarded) {
                        FirebaseConn.signUp(
                          ctx,
                          matric,
                          password,
                          { isNewUserObject ->
                            isNewUserObject?.let { isNewUser ->
                              if (isNewUser) {
                                // Add face
                                user = FirebaseConn.getUser()
                                newUser = true
                              } else {
                                signInToFirebase(matric, password)
                              }
                            }
                              ?: run {
                                // Failed to sign in
                                Toast.makeText(ctx, "Auth failed.", Toast.LENGTH_SHORT).show()
                                // Do not go to next screen
                              }
                          },
                        )
                      } else {
                        signInToFirebase(matric, password)
                      }
                    },
                  )

                user != null && newUser && !onboarded -> {
                  // Add face (new user)
                  OnboardingCameraScreen(studentId = matricNo, onAllPosesCaptured={
                    faceEmbData->
                    // Add to firestore
                    // onboarded=true
                    // AppPrefs.setOnboardingCompleted(true)
                    // AppPrefs.setMatricNumber(matric)
                  })
                }

                user != null && !newUser && !onboarded -> {
                  // Verify face (existing user who hasn't completed onboarding? Possibly re-enroll)
                  Text("Verify Face Screen")
                  VerifyFaceScreen(storedEmbData=FirebaseConn.fetchFaceEmbeddings(matricNo),onFaceVerified={})
                }

                user != null && onboarded -> {
                  // Main app screen
                  Text("Main Screen – Attendance")
                  // Replace with your main UI
                }

                else -> {
                  // Fallback (should never happen)
                  Text("Unknown state")
                }
              }
            }
          }
        }
      }
    }
  }
}
