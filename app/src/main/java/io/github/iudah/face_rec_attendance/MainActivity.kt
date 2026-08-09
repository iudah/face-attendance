package io.github.iudah.face_rec_attendance

import android.app.Activity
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseUser
import io.github.iudah.face_rec_attendance.camera.OnboardingCameraScreen
import io.github.iudah.face_rec_attendance.camera.VerifyFaceScreen
import io.github.iudah.face_rec_attendance.firebase.FaceEmbeddingData
import io.github.iudah.face_rec_attendance.firebase.FirebaseConn
import io.github.iudah.face_rec_attendance.session.SessionManager
import io.github.iudah.face_rec_attendance.session.SessionManagerFactory
import io.github.iudah.face_rec_attendance.storedstate.AppPrefs
import io.github.iudah.face_rec_attendance.ui.LecturerFlow
import io.github.iudah.face_rec_attendance.ui.LoginOnboardingScreen
import io.github.iudah.face_rec_attendance.ui.RoleSelectionScreen
import io.github.iudah.face_rec_attendance.ui.StudentCommonScreen
import io.github.iudah.face_rec_attendance.ui.theme.AppTheme
import io.github.iudah.face_rec_attendance.utils.UserRole

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    installSplashScreen()

    AppPrefs.init(this)
    val ctx = this
    val firebaseInitialized = FirebaseConn.initialize(ctx)
    val sessionManager = SessionManagerFactory.create(ctx)

    setContent {
      AppTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          AttendanceApp(
            firebaseInitialized = firebaseInitialized,
            sessionManager = sessionManager,
            context = ctx,
            activity = ctx,
          )
        }
      }
    }
  }
}

//  Screen state machine
sealed class Screen {
  object RoleSelection : Screen()

  object SignUp : Screen()

  object Login : Screen()

  object Onboarding : Screen()

  object Verification : Screen()

  object LecturerDashboard : Screen()

  object StudentDashboard : Screen()

  object Loading : Screen()
}

@Composable
fun AttendanceApp(
  firebaseInitialized: Boolean,
  sessionManager: SessionManager,
  context: android.content.Context,
  activity: Activity,
) {
  // Read persisted state
  val savedRole = AppPrefs.getUserRole()
  val savedOnboarded = AppPrefs.isOnboardingCompleted()
  val savedMatric = AppPrefs.getMatricNumber()

  //  UI state
  var userRole by remember { mutableStateOf(savedRole) }
  var user by remember { mutableStateOf<FirebaseUser?>(null) }
  var signedUp by remember { mutableStateOf(savedOnboarded && savedMatric != null) }
  var onboarded by remember { mutableStateOf(savedOnboarded) }
  var isNewUser by remember { mutableStateOf(false) }
  var userId by remember { mutableStateOf(savedMatric ?: "") }
  var fetchedEmbeddings by remember { mutableStateOf<FaceEmbeddingData?>(null) }

  var currentScreen by remember { mutableStateOf<Screen>(Screen.Loading) }

  //  Derive navigation from state
  LaunchedEffect(firebaseInitialized, user, userRole, isNewUser, onboarded, fetchedEmbeddings) {
    if (!firebaseInitialized) {
      // Firebase not ready, stay loading
      currentScreen = Screen.Loading
      return@LaunchedEffect
    }

    // If no role selected, show role selection
    if (userRole == null) {
      currentScreen = Screen.RoleSelection
      return@LaunchedEffect
    }

    if (!signedUp) {
      currentScreen = Screen.SignUp
      return@LaunchedEffect
    }

    user = FirebaseConn.getUser()
    // If user is not signed in, show login
    if (user == null) {
      currentScreen = Screen.Login
      return@LaunchedEffect
    }

    // If user is signed in and role is lecturer, go to lecturer dashboard
    if (userRole == UserRole.LECTURER) {
      AppPrefs.setUserRole(UserRole.LECTURER)
      AppPrefs.setOnboardingCompleted(true)
      AppPrefs.setMatricNumber(userId)
      currentScreen = Screen.LecturerDashboard
      return@LaunchedEffect
    }

    // Now student flow
    if (!savedOnboarded && !BuildConfig.SKIP_FACE_REG) {
      // If new user, go to onboarding (capture face)
      if (isNewUser) {
        currentScreen = Screen.Onboarding
      } else {
        // Existing user who hasn't onboarded – verify face
        if (fetchedEmbeddings != null) {
          currentScreen = Screen.Verification
        } else {
          // Fetch embeddings (will trigger recomposition)
          currentScreen = Screen.Loading
        }
      }
    } else {
      // Onboarding complete -> student dashboard
      AppPrefs.setUserRole(UserRole.STUDENT)
      AppPrefs.setOnboardingCompleted(true)
      AppPrefs.setMatricNumber(userId)
      currentScreen = Screen.StudentDashboard
    }
  }

  // Firestore fetch trigger for student verification
  LaunchedEffect(userId, userRole, onboarded, isNewUser) {
    if (
      userRole == UserRole.STUDENT &&
        !onboarded &&
        !isNewUser &&
        user != null &&
        fetchedEmbeddings == null &&
        !BuildConfig.SKIP_FACE_REG
    ) {
      FirebaseConn.fetchFaceEmbeddings(
        userId,
        onSuccess = { data -> fetchedEmbeddings = data },
        onFailure = { e ->
          Toast.makeText(context, "Failed to load face data: ${e.message}", Toast.LENGTH_SHORT)
            .show()
        },
      )
    }
  }

  //  Render current screen
  Box(modifier = Modifier.fillMaxSize()) {
    when (currentScreen) {
      Screen.Loading -> {
        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
      }

      Screen.RoleSelection -> {
        RoleSelectionScreen { selectedRole ->
          AppPrefs.setUserRole(selectedRole)
          userRole = selectedRole
        }
      }

      Screen.SignUp -> {
        LoginOnboardingScreen(
          isOnboarding = false,
          labelText = if (userRole == UserRole.STUDENT) "Matric Number" else "Lecturer Id",
          onAction = { matric, password, onCompleted ->
            userId = matric
            FirebaseConn.signUp(
              activity,
              matric,
              password,
              { isNew ->
                onCompleted()
                user = FirebaseConn.getUser()
                isNewUser = isNew ?: false
                if (isNew == null) {
                  Toast.makeText(context, "Sign-Up failed.", Toast.LENGTH_SHORT).show()
                } else {
                  signedUp = true
                }
              },
            )
          },
        )
      }

      Screen.Login -> {
        LoginOnboardingScreen(
          isOnboarding = false,
          labelText = if (userRole == UserRole.STUDENT) "Matric Number" else "Lecturer Id",
          onAction = { matric, password, onCompleted ->
            userId = matric
            FirebaseConn.signIn(
              matric,
              password,
              { isNew ->
                onCompleted()
                user = FirebaseConn.getUser()
                isNewUser = isNew ?: false
                if (isNew == null) {
                  Toast.makeText(context, "Sign-in failed.", Toast.LENGTH_SHORT).show()
                }
              },
            )
          },
        )
      }

      Screen.Onboarding -> {
        OnboardingCameraScreen(
          studentId = userId,
          onAllPosesCaptured = { faceEmbData ->
            FirebaseConn.saveFaceEmbeddings(
              faceEmbData,
              onSuccess = {
                onboarded = true
                signedUp = true
              },
              onFailure = { e ->
                Toast.makeText(context, "Failed to save face: ${e.message}", Toast.LENGTH_SHORT)
                  .show()
              },
            )
          },
        )
      }

      Screen.Verification -> {
        if (fetchedEmbeddings != null) {
          VerifyFaceScreen(
            storedEmbData = fetchedEmbeddings!!,
            onFaceVerified = {
              onboarded = true
              signedUp = true
            },
          )
        } else {
          Text("No face data found. Please contact support.")
        }
      }

      Screen.LecturerDashboard -> {
        LecturerFlow(lecturerId = userId, sessionManager = sessionManager)
      }

      Screen.StudentDashboard -> {
        StudentCommonScreen(studentId = userId, sessionManager = sessionManager)
      }
    }
  }
}
