package io.github.iudah.face_rec_attendance

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseUser
import io.github.iudah.face_rec_attendance.camera.OnboardingCameraScreen
import io.github.iudah.face_rec_attendance.camera.VerifyFaceScreen
import io.github.iudah.face_rec_attendance.embedding.FaceEmbeddingExtractor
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
    FaceEmbeddingExtractor.initialize(ctx)
    setContent {
      AppTheme(dynamicColor = false) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          BackPressHandler()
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
  val freshInstall = AppPrefs.isFreshInstall()

  //  UI state
  var userRole by remember { mutableStateOf(savedRole) }
  var user by remember { mutableStateOf<FirebaseUser?>(null) }
  var onboarded by remember { mutableStateOf(savedOnboarded) }
  var signedUp by remember { mutableStateOf(savedOnboarded ?: false) }
  var enrollOccurred by remember { mutableStateOf(savedOnboarded?:false) }
  var faceVerified by remember { mutableStateOf(savedOnboarded?:false) }
  var userId by remember { mutableStateOf(savedMatric ?: "") }
  var fetchedEmbeddings by remember { mutableStateOf<FaceEmbeddingData?>(null) }

  var currentScreen by remember { mutableStateOf<Screen>(Screen.Loading) }

  //  Derive navigation from state
  LaunchedEffect(
    firebaseInitialized,
    user,
    userRole,
    onboarded,
    fetchedEmbeddings,
    signedUp,
    enrollOccurred,
    faceVerified,
  ) {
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
    if (!onboarded && !BuildConfig.SKIP_FACE_REG) {
      // If not onboard, onboard (capture face)
      currentScreen = Screen.Onboarding
    } else {
      // ---
      // Student is signed in and has an onboarding status
      if (!BuildConfig.SKIP_FACE_REG && !enrollOccurred && fetchedEmbeddings != null) {
        // Face data exists → verify before dashboard
        currentScreen = Screen.Verification
      } else if (fetchedEmbeddings == null && !faceVerified && !BuildConfig.SKIP_FACE_REG) {
        // No face data → go to Onboarding (re‑enroll)
        currentScreen = Screen.Onboarding
      } else {
        // SKIP_FACE_REG is true or no face data needed → dashboard
        AppPrefs.setUserRole(UserRole.STUDENT)
        AppPrefs.setOnboardingCompleted(true)
        AppPrefs.setMatricNumber(userId)
        currentScreen = Screen.StudentDashboard
      }
      // ---

      /*if (freshInstall && !BuildConfig.SKIP_FACE_REG) {
        // Existing user who hasn't onboarded – verify face
        if (fetchedEmbeddings != null) {
          currentScreen = Screen.Verification
        } else {
          // Fetch embeddings (will trigger recomposition)
          currentScreen = Screen.Loading
        }
      } else {
        // Onboarding complete -> student dashboard
        AppPrefs.setUserRole(UserRole.STUDENT)
        AppPrefs.setOnboardingCompleted(true)
        AppPrefs.setMatricNumber(userId)
        currentScreen = Screen.StudentDashboard
      }*/
    }
  }

  // Firestore fetch trigger for student verification
  LaunchedEffect(userId, userRole, onboarded, user, signedUp) {
    if (
      userRole == UserRole.STUDENT &&
        user != null &&
        fetchedEmbeddings == null &&
        !enrollOccurred &&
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
                user = FirebaseConn.getUser()
                FirebaseConn.isOnboarded(
                  userId,
                  onSuccess = { userOnboarded ->
                    onboarded = userOnboarded
                    signedUp = true
                    onCompleted()
                  },
                  onFailure = { e ->
                    Toast.makeText(
                        context,
                        "Failed to load onboarding status: ${e.message}",
                        Toast.LENGTH_SHORT,
                      )
                      .show()
                    // Allow onboarding anyway
                    onboarded = false
                    signedUp = true
                    onCompleted()
                  },
                )
              },
              onCompleted,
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
                user = FirebaseConn.getUser()
                FirebaseConn.isOnboarded(
                  userId,
                  onSuccess = { userOnboarded ->
                    onboarded = userOnboarded
                    signedUp = true
                    onCompleted()
                  },
                  onFailure = { e ->
                    Toast.makeText(
                        context,
                        "Failed to load onboarding status: ${e.message}",
                        Toast.LENGTH_SHORT,
                      )
                      .show()
                    // Allow onboarding anyway
                    onboarded = false
                    signedUp = true
                    onCompleted()
                  },
                )
              },
              onCompleted,
            )
          },
        )
      }

      Screen.Onboarding -> {
        OnboardingCameraScreen(
          studentId = userId,
          onAllPosesCaptured = { faceEmbData, onError ->
            Toast.makeText(context, "Uploading embedding", Toast.LENGTH_SHORT).show()
            FirebaseConn.saveFaceEmbeddings(
              faceEmbData,
              onSuccess = {
                onboarded = true
                faceVerified = true
                enrollOccurred = true
              },
              onFailure = { e ->
                Toast.makeText(context, "Failed to save face: ${e.message}", Toast.LENGTH_SHORT)
                  .show()
                onError()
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
              faceVerified = true
              enrollOccurred = true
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

@Composable
fun BackPressHandler() {
  var lastBackPressTime by remember { mutableStateOf(0L) }
  val context = LocalContext.current

  BackHandler {
    val currentTime = System.currentTimeMillis()
    if (currentTime - lastBackPressTime < 2000) {
      // Double press within 2 seconds, close the app
      if (context is Activity) {
        context.finishAffinity() // Finishes all activities
        FaceEmbeddingExtractor.close()
      }
    } else {
      Toast.makeText(context, "Press once more to close", Toast.LENGTH_SHORT).show()
      lastBackPressTime = currentTime
    }
  }
}
