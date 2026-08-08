package io.github.iudah.face_rec_attendance

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseUser
import io.github.iudah.face_rec_attendance.camera.OnboardingCameraScreen
import io.github.iudah.face_rec_attendance.camera.VerifyFaceScreen
import io.github.iudah.face_rec_attendance.firebase.FaceEmbeddingData
import io.github.iudah.face_rec_attendance.firebase.FirebaseConn
import io.github.iudah.face_rec_attendance.session.SessionManagerFactory
import io.github.iudah.face_rec_attendance.storedstate.AppPrefs
import io.github.iudah.face_rec_attendance.ui.LecturerScreen
import io.github.iudah.face_rec_attendance.ui.LoginOnboardingScreen
import io.github.iudah.face_rec_attendance.ui.RoleSelectionScreen
import io.github.iudah.face_rec_attendance.ui.theme.AppTheme
import io.github.iudah.face_rec_attendance.utils.UserRole

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    installSplashScreen()

    AppPrefs.init(this)
    val role = AppPrefs.getUserRole()

    val firebaseInitd = FirebaseConn.initialize(this)
    val ctx = this
    val sessionManager = SessionManagerFactory.create(ctx)

    setContent {
      AppTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          var onboarded by remember { mutableStateOf(AppPrefs.isOnboardingCompleted()) }
          var user by remember { mutableStateOf<FirebaseUser?>(null /*FirebaseConn.getUser()*/) }
          var newUser by remember { mutableStateOf(false) }
          var userId by remember { mutableStateOf("") }
          var showVerifyFace by remember { mutableStateOf(false) }
          var fetchedEmbData by remember { mutableStateOf<FaceEmbeddingData?>(null) }
          var userRole by remember { mutableStateOf(role) }

          val sessionManager = SessionManagerFactory.create(ctx)

          if (userRole == null) {
            // Show role selection
            RoleSelectionScreen { selectedRole ->
              AppPrefs.setUserRole(selectedRole)
              userRole = selectedRole
            }
            return@Surface
          }

          val signInToFirebase: (matric: String, password: String) -> Unit = { matric, password ->
            userId = matric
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
                    labelText =
                      userRole?.let { role ->
                        if (role == UserRole.STUDENT) "Matric Number" else "Lecturer Id"
                      } ?: "",
                    onAction = { matric, password ->
                      userId = matric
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
                  when (userRole) {
                    UserRole.STUDENT ->
                      // Add face (new user)
                      OnboardingCameraScreen(
                        studentId = userId,
                        onAllPosesCaptured = { faceEmbData ->
                          // Add to firestore
                          FirebaseConn.saveFaceEmbeddings(
                            faceEmbData,
                            onSuccess = {
                              onboarded = true
                              AppPrefs.setOnboardingCompleted(true)
                              AppPrefs.setMatricNumber(userId)
                            },
                            onFailure = { e ->
                              Toast.makeText(ctx, "${e.message}", Toast.LENGTH_SHORT).show()
                            },
                          )
                        },
                      )

                    UserRole.LECTURER ->
                      // Lecturer screen
                      LecturerScreen(lecturerId = userId, sessionManager = sessionManager)

                    else -> Text("Unknown State")
                  }
                }

                user != null && !newUser && !onboarded -> {
                  when (userRole) {
                    UserRole.STUDENT ->
                      // Student
                      if (showVerifyFace && fetchedEmbData != null) {
                        VerifyFaceScreen(
                          storedEmbData = fetchedEmbData!!,
                          onFaceVerified = { onboarded = true },
                        )
                      } else {
                        LaunchedEffect(Unit) {
                          if (userRole == UserRole.STUDENT)
                            FirebaseConn.fetchFaceEmbeddings(
                              userId,
                              onSuccess = { data ->
                                fetchedEmbData = data
                                showVerifyFace = true
                              },
                              onFailure = { e ->
                                Toast.makeText(ctx, "${e.message}", Toast.LENGTH_SHORT).show()
                              },
                            )
                        }
                        CircularProgressIndicator()
                      }
                    UserRole.LECTURER ->
                      // Lecturer
                      LecturerScreen(lecturerId = userId, sessionManager = sessionManager)
                    else -> Text("Unknown State")
                  }
                }

                user != null && onboarded -> {
                  // Main app screen
                  // Connect FRA
                  // or
                  // Connect 3FA screen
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
