package io.github.iudah.face_rec_attendance.firebase

import android.app.Activity
import android.content.Context
import android.widget.Toast
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import io.github.iudah.face_rec_attendance.BuildConfig

object FirebaseConn {
  private var initialized = false

  private lateinit var auth: FirebaseAuth // by lazy { FirebaseAuth.getInstance() }
  private lateinit var firestore: FirebaseFirestore // by lazy { FirebaseFirestore.getInstance() }
  private lateinit var ctx: Context
  private var user: FirebaseUser? = null

  fun initialize(context: Context): Boolean {
    if (initialized) return true
    ctx = context

    return try {
      FirebaseApp.initializeApp(context)
      if (BuildConfig.DEBUG) FirebaseFirestore.setLoggingEnabled(true)

      auth = FirebaseAuth.getInstance()
      firestore = FirebaseFirestore.getInstance()
      user = auth.currentUser

      if (BuildConfig.USE_FIREBASE_EMULATOR) {
        val host = "127.0.0.1"
        auth.useEmulator(host, 9099)
        firestore.useEmulator(host, 8080)
      }

      initialized = true
      true
    } catch (e: Exception) {
      e.printStackTrace()
      false
    }
  }

  fun isInitialized(): Boolean = initialized

  fun getUser(): FirebaseUser? = auth.currentUser

  fun signIn(
    studentId: String = "dummy",
    password: String = "",
    onResult: (isNewUser: Boolean?) -> Unit,
  ) {
    val email = "$studentId@university.local" // Convert matric to email
    val signInFuture = auth.signInWithEmailAndPassword(email, password)
    // if (BuildConfig.USE_FIREBASE_EMULATOR) {
    // auth.signInAnonymously()
    // } else {
    // }
    signInFuture
      .addOnSuccessListener { authResult ->
        user = authResult.user
        if (user == null) {
          onResult(null)
          return@addOnSuccessListener
        }
        val uid = user!!.uid
        firestore
          .collection("users")
          .document(uid)
          .get()
          .addOnSuccessListener { doc -> onResult(!doc.exists()) }
          .addOnFailureListener {
            auth.signOut()
            onResult(null)
          }
      }
      .addOnFailureListener { e ->
        when (e) {
          is FirebaseAuthInvalidUserException -> {
            Toast.makeText(ctx, "Account exists or is disabled.", Toast.LENGTH_SHORT).show()
          }
          is FirebaseAuthInvalidCredentialsException -> {
            Toast.makeText(ctx, "Wrong password.", Toast.LENGTH_SHORT).show()
          }
          is FirebaseNetworkException -> {
            Toast.makeText(ctx, "Internet failed while sign-in.", Toast.LENGTH_SHORT).show()
          }
          else -> {
            val message = e?.localizedMessage ?: "Authentication failed"
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
          }
        }
      }
  }

  fun signUp(
    activity: Activity,
    studentId: String = "dummy",
    password: String = "",
    onResult: (isNewUser: Boolean?) -> Unit,
  ) {
    val email = "$studentId@university.local" // Convert matric to email
    val signUpFuture = auth.createUserWithEmailAndPassword(email, password)
    // if (BuildConfig.USE_FIREBASE_EMULATOR) {
    // auth.signInAnonymously()
    // } else {
    // }
    signUpFuture.addOnCompleteListener(activity) { authResult ->
      if (authResult.isSuccessful) {
        user = auth.currentUser
        onResult(true)
      } else {
        val exception = authResult.exception
        when (exception) {
          is FirebaseAuthWeakPasswordException -> {
            Toast.makeText(
                ctx,
                "Your password is weak. Use atleast 8 characters.",
                Toast.LENGTH_SHORT,
              )
              .show()
          }
          is FirebaseAuthInvalidCredentialsException -> {
            Toast.makeText(ctx, "Weird stuff.", Toast.LENGTH_SHORT).show()
          }
          is FirebaseAuthUserCollisionException -> {
            onResult(false)
          }
          else -> {
            val message = exception?.localizedMessage ?: "Authentication failed"
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
          }
        }
      }
    }
  }

  fun fetchFaceEmbeddings(
    studentId: String,
    onSuccess: (FaceEmbeddingData?) -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("face_embeddings")
      .document(studentId)
      .get()
      .addOnSuccessListener { doc ->
        if (doc.exists()) {
          onSuccess(FaceEmbeddingData.fromMap(doc.data ?: emptyMap()))
        } else {
          onSuccess(null)
        }
      }
      .addOnFailureListener(onFailure)
  }

  fun saveFaceEmbeddings(
    data: FaceEmbeddingData,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("face_embeddings")
      .document(data.studentId)
      .set(data.toMap())
      .addOnSuccessListener { onSuccess() }
      .addOnFailureListener(onFailure)
  }

  fun saveAttendanceSession(
    session: AttendanceSession,
    onSuccess: (sessionId: String) -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("sessions")
      .add(session.toMap())
      .addOnSuccessListener { doc -> onSuccess(doc.id) }
      .addOnFailureListener(onFailure)
  }
}
